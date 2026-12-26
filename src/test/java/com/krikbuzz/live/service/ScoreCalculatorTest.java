package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.ExtraType;
import com.krikbuzz.live.entity.Match;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScoreCalculatorTest {

    private final ScoreCalculator calculator = new ScoreCalculator(20);

    @Test
    void totalsBatRunsAndExtrasButCountsOnlyLegalBallsForOversAndRunRate() {
        List<Ball> deliveries = List.of(
                ball(1, 0, 0, ExtraType.NONE, true, false),
                ball(0, 2, 0, ExtraType.WIDE, false, false),
                ball(4, 1, 0, ExtraType.NO_BALL, false, false),
                ball(0, 0, 0, ExtraType.NONE, true, true),
                ball(2, 0, 0, ExtraType.NONE, true, false),
                ball(6, 0, 0, ExtraType.NONE, true, false));

        InningsScore score = calculator.calculate(1, deliveries);

        assertEquals(16, score.runs());
        assertEquals(1, score.wickets());
        assertEquals(4, score.legalBalls());
        assertEquals("0.4", score.overs());
        assertEquals("24.00", score.runRate().toPlainString());
    }

    @Test
    void formatsCompletedOversAndKeepsIllegalDeliveriesInTheSameOver() {
        List<Ball> deliveries = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            deliveries.add(ball(1, 0, i, ExtraType.NONE, true, false));
        }
        deliveries.add(ball(0, 1, 1, ExtraType.WIDE, false, false));

        InningsScore score = calculator.calculate(1, deliveries);

        assertEquals(7, score.runs());
        assertEquals(6, score.legalBalls());
        assertEquals("1.0", score.overs());
        assertFalse(Boolean.TRUE.equals(deliveries.get(6).getLegalDelivery()));
    }

    @Test
    void completesInningsAtOversLimitOrTenWicketsAndAdvancesInnings() {
        InningsScore oversComplete = calculator.calculate(1, legalBalls(120));
        InningsScore allOut = calculator.calculate(2, wickets(10));

        assertTrue(calculator.isInningsComplete(oversComplete));
        assertTrue(calculator.isInningsComplete(allOut));
        assertEquals("20.0", oversComplete.overs());
        assertEquals(3, calculator.nextInnings(2));
    }

    @Test
    void validatesOversConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> new ScoreCalculator(0));
    }

    private List<Ball> legalBalls(int count) {
        List<Ball> balls = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            balls.add(ball(0, 0, i, ExtraType.NONE, true, false));
        }
        return balls;
    }

    private List<Ball> wickets(int count) {
        List<Ball> balls = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            balls.add(ball(0, 0, i, ExtraType.NONE, true, true));
        }
        return balls;
    }

    private Ball ball(int runs, int extras, int sequence, ExtraType type, boolean legal, boolean wicket) {
        Ball ball = new Ball(new Match("test", "Home", "Away"), (long) sequence + 1, 1, 0, sequence + 1);
        ball.setRunsScored(runs);
        ball.setExtras(extras);
        ball.setExtraType(type);
        ball.setLegalDelivery(legal);
        ball.setWicket(wicket);
        return ball;
    }
}
