package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.LeaderboardEntry;
import com.krikbuzz.live.dto.PredictionRequest;
import com.krikbuzz.live.dto.PredictionResponse;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.entity.RunsBucket;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.exception.ResourceConflictException;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.PredictionRepository;
import com.krikbuzz.live.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class PredictionService {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;
    private final UserRepository userRepository;
    private final ScoreCalculator scoreCalculator;

    public PredictionService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            PredictionRepository predictionRepository,
            UserRepository userRepository,
            ScoreCalculator scoreCalculator) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
        this.userRepository = userRepository;
        this.scoreCalculator = scoreCalculator;
    }

    @Transactional
    public PredictionResponse predictNextOver(String matchIdentifier, UUID userId, PredictionRequest request) {
        Match match = findMatchForUpdate(matchIdentifier);
        User user = userRepository.findById(Objects.requireNonNull(userId))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        OverTarget target = nextOver(match);

        if ((request.innings() == null) != (request.over() == null)
                || (request.innings() != null
                        && (request.innings() != target.innings() || request.over() != target.over()))) {
            throw new ResourceConflictException("Prediction must target the next unlocked over");
        }
        if (ballRepository.existsByMatchIdAndInningsNumberAndOverNumber(
                match.getId(), target.innings(), target.over() - 1)) {
            throw new ResourceConflictException("Predictions for this over are locked");
        }
        if (predictionRepository.findByUserIdAndMatchIdAndInningsNumberAndOverNumber(
                userId, match.getId(), target.innings(), target.over()).isPresent()) {
            throw new ResourceConflictException("You have already predicted this over");
        }

        Prediction prediction = new Prediction(user, match, target.innings(), target.over(), request.bucket());
        return PredictionResponse.from(predictionRepository.save(prediction));
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> getLeaderboard(String matchIdentifier) {
        Match match = findMatch(matchIdentifier);
        Map<UUID, UserPoints> totals = new HashMap<>();
        for (Prediction prediction : predictionRepository.findByMatchIdWithUser(match.getId())) {
            User user = prediction.getUser();
            UUID userId = Objects.requireNonNull(user.getId());
            totals.compute(userId, (ignored, current) -> current == null
                    ? new UserPoints(userId, user.getUsername(), prediction.getPoints())
                    : current.withPoints(current.points() + prediction.getPoints()));
        }

        List<UserPoints> ranked = new ArrayList<>(totals.values());
        ranked.sort((first, second) -> {
            int pointsOrder = Integer.compare(second.points(), first.points());
            if (pointsOrder != 0) {
                return pointsOrder;
            }
            int usernameOrder = first.username().compareTo(second.username());
            return usernameOrder != 0 ? usernameOrder : first.userId().compareTo(second.userId());
        });

        List<LeaderboardEntry> leaderboard = new ArrayList<>(ranked.size());
        int rank = 0;
        int previousPoints = Integer.MIN_VALUE;
        for (int index = 0; index < ranked.size(); index++) {
            UserPoints entry = ranked.get(index);
            if (entry.points() != previousPoints) {
                rank = index + 1;
                previousPoints = entry.points();
            }
            leaderboard.add(new LeaderboardEntry(rank, entry.userId(), entry.username(), entry.points()));
        }
        return leaderboard;
    }

    @Transactional
    public void scoreCompletedOver(UUID matchId, int inningsNumber, int overNumber) {
        List<Prediction> predictions = predictionRepository.findByMatchIdAndInningsNumberAndOverNumberAndSettledFalse(
                matchId, inningsNumber, overNumber);
        if (predictions.isEmpty()) {
            return;
        }

        int actualRuns = ballRepository.findByMatchIdAndInningsNumberOrderBySequenceNumberAsc(matchId, inningsNumber)
                .stream()
                .filter(ball -> ball.getOverNumber() == overNumber - 1)
                .mapToInt(ball -> value(ball.getRunsScored()) + value(ball.getExtras()))
                .sum();
        RunsBucket actualBucket = RunsBucket.forRuns(actualRuns);
        for (Prediction prediction : predictions) {
            prediction.setPoints(prediction.getRunsBucket().pointsFor(actualBucket));
            prediction.setSettled(true);
        }
        predictionRepository.saveAll(predictions);
    }

    private OverTarget nextOver(Match match) {
        Ball latest = ballRepository.findTopByMatchIdOrderBySequenceNumberDesc(
                Objects.requireNonNull(match.getId())).orElse(null);
        int inningsNumber = latest == null ? 1 : latest.getInningsNumber();
        List<Ball> inningsBalls = ballRepository.findByMatchIdAndInningsNumberOrderBySequenceNumberAsc(
                match.getId(), inningsNumber);
        InningsScore score = scoreCalculator.calculate(inningsNumber, inningsBalls);
        if (scoreCalculator.isInningsComplete(score)) {
            inningsNumber = scoreCalculator.nextInnings(inningsNumber);
            return new OverTarget(inningsNumber, 1);
        }
        int currentOverIndex = score.legalBalls() / 6;
        int nextOverNumber = currentOverIndex + 1;
        if (ballRepository.existsByMatchIdAndInningsNumberAndOverNumber(
                match.getId(), inningsNumber, currentOverIndex)) {
            nextOverNumber++;
        }
        return new OverTarget(inningsNumber, nextOverNumber);
    }

    private Match findMatch(String identifier) {
        return matchRepository.findByMatchKey(identifier)
                .or(() -> parseUuid(identifier).flatMap(matchRepository::findById))
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + identifier));
    }

    private Match findMatchForUpdate(String identifier) {
        return matchRepository.findByMatchKeyForUpdate(identifier)
                .or(() -> parseUuid(identifier).flatMap(matchRepository::findByIdForUpdate))
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + identifier));
    }

    private java.util.Optional<UUID> parseUuid(String value) {
        try {
            return java.util.Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException exception) {
            return java.util.Optional.empty();
        }
    }

    private int value(Integer value) {
        return Objects.requireNonNullElse(value, 0);
    }

    private record OverTarget(int innings, int over) {
    }

    private record UserPoints(UUID userId, String username, int points) {
        private UserPoints withPoints(int updatedPoints) {
            return new UserPoints(userId, username, updatedPoints);
        }
    }
}
