package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

@Component
public class ScoreCalculator {

    private final int oversPerInnings;

    public ScoreCalculator(@Value("${app.simulation.overs-per-innings:20}") int oversPerInnings) {
        if (oversPerInnings < 1) {
            throw new IllegalArgumentException("Overs per innings must be positive");
        }
        this.oversPerInnings = oversPerInnings;
    }

    public InningsScore calculate(int inningsNumber, List<Ball> deliveries) {
        int runs = deliveries.stream()
                .mapToInt(ball -> value(ball.getRunsScored()) + value(ball.getExtras()))
                .sum();
        int wickets = (int) deliveries.stream().filter(ball -> Boolean.TRUE.equals(ball.getWicket())).count();
        int legalBalls = (int) deliveries.stream()
                .filter(ball -> Boolean.TRUE.equals(ball.getLegalDelivery()))
                .count();
        return new InningsScore(
                inningsNumber,
                runs,
                wickets,
                legalBalls,
                formatOvers(legalBalls),
                runRate(runs, legalBalls));
    }

    public boolean isInningsComplete(InningsScore score) {
        return score.legalBalls() >= oversPerInnings * 6 || score.wickets() >= 10;
    }

    public int nextInnings(int inningsNumber) {
        return inningsNumber + 1;
    }

    public String formatOvers(int legalBalls) {
        if (legalBalls < 0) {
            throw new IllegalArgumentException("Legal balls cannot be negative");
        }
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    private BigDecimal runRate(int runs, int legalBalls) {
        if (legalBalls == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return BigDecimal.valueOf(runs * 6L)
                .divide(BigDecimal.valueOf(legalBalls), 2, RoundingMode.HALF_UP);
    }

    private int value(Integer value) {
        return Objects.requireNonNullElse(value, 0);
    }
}
