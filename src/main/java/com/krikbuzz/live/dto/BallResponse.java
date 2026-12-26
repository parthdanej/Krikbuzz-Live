package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.ExtraType;

import java.time.Instant;

public record BallResponse(
        long sequence,
        long seq,
        int innings,
        int over,
        int ball,
        String batsman,
        String bowler,
        int runsScored,
        int extras,
        ExtraType extraType,
        boolean legalDelivery,
        boolean wicket,
        String commentary,
        Instant createdAt) {

    public static BallResponse from(Ball ball) {
        return new BallResponse(
                ball.getSequenceNumber(),
                ball.getSequenceNumber(),
                ball.getInningsNumber(),
                ball.getOverNumber(),
                ball.getBallNumber(),
                ball.getBatsman(),
                ball.getBowler(),
                ball.getRunsScored(),
                ball.getExtras(),
                ball.getExtraType() == null ? ExtraType.NONE : ball.getExtraType(),
                Boolean.TRUE.equals(ball.getLegalDelivery()),
                Boolean.TRUE.equals(ball.getWicket()),
                ball.getCommentary(),
                ball.getCreatedAt());
    }
}
