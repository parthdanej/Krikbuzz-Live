package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.entity.RunsBucket;

import java.time.Instant;
import java.util.UUID;

public record PredictionResponse(
        UUID id,
        String matchId,
        int innings,
        int over,
        RunsBucket runsBucket,
        int points,
        boolean settled,
        Instant createdAt) {

    public static PredictionResponse from(Prediction prediction) {
        return new PredictionResponse(
                prediction.getId(),
                prediction.getMatch().getMatchKey(),
                prediction.getInningsNumber(),
                prediction.getOverNumber(),
                prediction.getRunsBucket(),
                prediction.getPoints(),
                Boolean.TRUE.equals(prediction.getSettled()),
                prediction.getCreatedAt());
    }
}
