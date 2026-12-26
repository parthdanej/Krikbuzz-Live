package com.krikbuzz.live.dto;

import java.time.Instant;

public record HealthResponse(
        String status, String serviceStatus, String database, String service, Instant timestamp) {
}