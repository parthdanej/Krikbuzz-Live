package com.krikbuzz.live.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.krikbuzz.live.entity.RunsBucket;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PredictionRequest(
        @JsonAlias("runsBucket") @NotNull RunsBucket bucket,
        @Positive Integer innings,
        @Positive Integer over) {
}
