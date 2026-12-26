package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.dto.MatchSummary;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.MatchStatus;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.MatchRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class MatchEngineService {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final DeliveryGenerator deliveryGenerator;
    private final ScoreCalculator scoreCalculator;
    private final PredictionService predictionService;
    private final ApplicationEventPublisher eventPublisher;

    public MatchEngineService(
            MatchRepository matchRepository,
            BallRepository ballRepository,
            DeliveryGenerator deliveryGenerator,
            ScoreCalculator scoreCalculator,
            PredictionService predictionService,
            ApplicationEventPublisher eventPublisher) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.deliveryGenerator = deliveryGenerator;
        this.scoreCalculator = scoreCalculator;
        this.predictionService = predictionService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<MatchSummary> listMatches() {
        return matchRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::summarize)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BallResponse> getBalls(String matchId, long sinceSequence) {
        if (sinceSequence < 0) {
            throw new IllegalArgumentException("Sequence number must not be negative");
        }
        Match match = findMatch(matchId);
        return ballRepository.findByMatchIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                        match.getId(), sinceSequence)
                .stream()
                .map(BallResponse::from)
                .toList();
    }

    @Transactional
    public MatchSummary enableSimulation(String matchId) {
        Match match = findMatchForUpdate(matchId);
        match.setSimulationEnabled(true);
        match.setStatus(MatchStatus.LIVE);
        if (match.getStartedAt() == null) {
            match.setStartedAt(Instant.now());
        }
        return summarize(matchRepository.save(match));
    }

    @Transactional
    public BallResponse simulateNextDelivery(String matchKey) {
        Match match = matchRepository.findByMatchKeyForUpdate(matchKey)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchKey));
        Ball latest = ballRepository.findTopByMatchIdOrderBySequenceNumberDesc(match.getId()).orElse(null);
        int inningsNumber = latest == null ? 1 : latest.getInningsNumber();
        List<Ball> inningsBalls = ballRepository.findByMatchIdAndInningsNumberOrderBySequenceNumberAsc(
                match.getId(), inningsNumber);
        InningsScore score = scoreCalculator.calculate(inningsNumber, inningsBalls);
        if (scoreCalculator.isInningsComplete(score)) {
            inningsNumber = scoreCalculator.nextInnings(inningsNumber);
            inningsBalls = List.of();
            score = scoreCalculator.calculate(inningsNumber, inningsBalls);
        }

        int legalBalls = score.legalBalls();
        long sequenceNumber = latest == null ? 1L : Math.addExact(latest.getSequenceNumber(), 1L);
        DeliveryOutcome outcome = deliveryGenerator.nextOutcome();
        Ball delivery = new Ball(
                match,
                sequenceNumber,
                inningsNumber,
                legalBalls / 6,
                legalBalls % 6 + 1);
        delivery.setRunsScored(outcome.runsScored());
        delivery.setExtras(outcome.extras());
        delivery.setExtraType(outcome.extraType());
        delivery.setLegalDelivery(outcome.legalDelivery());
        delivery.setWicket(outcome.wicket());
        delivery.setBatsman(match.getHomeTeam() + " Batter " + (sequenceNumber % 11 + 1));
        delivery.setBowler(match.getAwayTeam() + " Bowler " + (sequenceNumber % 5 + 1));
        delivery.setCommentary(outcome.commentary());

        match.setStatus(MatchStatus.LIVE);
        if (match.getStartedAt() == null) {
            match.setStartedAt(Instant.now());
        }
        matchRepository.save(match);
        Ball savedDelivery = ballRepository.save(delivery);
        int completedInnings = savedDelivery.getInningsNumber();
        List<Ball> updatedInnings = ballRepository.findByMatchIdAndInningsNumberOrderBySequenceNumberAsc(
                match.getId(), completedInnings);
        InningsScore updatedScore = scoreCalculator.calculate(completedInnings, updatedInnings);
        if ((Boolean.TRUE.equals(savedDelivery.getLegalDelivery()) && savedDelivery.getBallNumber() == 6)
                || scoreCalculator.isInningsComplete(updatedScore)) {
            predictionService.scoreCompletedOver(
                    Objects.requireNonNull(match.getId()),
                    completedInnings,
                    savedDelivery.getOverNumber() + 1);
        }
        eventPublisher.publishEvent(new BallStoredEvent(
                match.getMatchKey(),
                Objects.requireNonNull(savedDelivery.getId()),
                BallResponse.from(savedDelivery)));
        return BallResponse.from(savedDelivery);
    }

    private MatchSummary summarize(Match match) {
        Ball latest = ballRepository.findTopByMatchIdOrderBySequenceNumberDesc(
                Objects.requireNonNull(match.getId())).orElse(null);
        int inningsNumber = latest == null ? 1 : latest.getInningsNumber();
        List<Ball> deliveries = ballRepository.findByMatchIdAndInningsNumberOrderBySequenceNumberAsc(
                match.getId(), inningsNumber);
        InningsScore score = scoreCalculator.calculate(inningsNumber, deliveries);
        String battingTeam = inningsNumber % 2 == 1 ? match.getHomeTeam() : match.getAwayTeam();
        return new MatchSummary(
                match.getMatchKey(),
                match.getHomeTeam(),
                match.getAwayTeam(),
                match.getStatus(),
                inningsNumber,
                battingTeam,
                score.runs(),
                score.wickets(),
                score.overs(),
                score.runRate(),
                latest == null ? 0L : latest.getSequenceNumber(),
                match.isSimulationEnabled());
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
}
