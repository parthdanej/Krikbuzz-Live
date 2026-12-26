package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.repository.BallRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class MatchStatisticsService {

    private final BallRepository ballRepository;

    public MatchStatisticsService(BallRepository ballRepository) {
        this.ballRepository = ballRepository;
    }

    @Transactional(readOnly = true)
    public MatchStatistics forMatch(UUID matchId) {
        int totalRuns = 0;
        int wickets = 0;
        int legalBalls = 0;
        Map<String, Integer> batterRuns = new HashMap<>();

        for (Ball ball : ballRepository.findByMatchIdOrderBySequenceNumberAsc(matchId)) {
            int runsScored = value(ball.getRunsScored());
            totalRuns = Math.addExact(totalRuns, Math.addExact(runsScored, value(ball.getExtras())));
            wickets += Boolean.TRUE.equals(ball.getWicket()) ? 1 : 0;
            legalBalls += Boolean.TRUE.equals(ball.getLegalDelivery()) ? 1 : 0;
            if (ball.getBatsman() != null && !ball.getBatsman().isBlank()) {
                String batsman = ball.getBatsman();
                Integer previousRuns = batterRuns.get(batsman);
                batterRuns.put(batsman, previousRuns == null
                        ? runsScored
                        : Math.addExact(previousRuns, runsScored));
            }
        }

        MatchStatistics.TopScorer topScorer = null;
        for (Map.Entry<String, Integer> entry : batterRuns.entrySet()) {
            if (topScorer == null || entry.getValue() > topScorer.runs()
                    || (entry.getValue() == topScorer.runs()
                    && entry.getKey().compareTo(topScorer.batsman()) < 0)) {
                topScorer = new MatchStatistics.TopScorer(entry.getKey(), entry.getValue());
            }
        }
        return new MatchStatistics(totalRuns, wickets, legalBalls, Optional.ofNullable(topScorer));
    }

    private int value(Integer value) {
        return Objects.requireNonNullElse(value, 0);
    }
}
