package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.BallResponse;

import java.util.UUID;

public record BallStoredEvent(String matchKey, UUID deliveryId, BallResponse delivery) {
}
