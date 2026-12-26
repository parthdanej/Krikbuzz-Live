package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.ExtraType;

public record DeliveryOutcome(
        int runsScored,
        int extras,
        ExtraType extraType,
        boolean wicket,
        String commentary) {

    public DeliveryOutcome {
        if (runsScored < 0 || extras < 0 || extraType == null || commentary == null || commentary.isBlank()) {
            throw new IllegalArgumentException("Invalid delivery outcome");
        }
        if (extraType == ExtraType.WIDE && runsScored != 0) {
            throw new IllegalArgumentException("Wide deliveries cannot score batter runs");
        }
        if (extraType == ExtraType.NONE && extras != 0) {
            throw new IllegalArgumentException("A delivery without extras must have zero extras");
        }
        if (extraType != ExtraType.NONE && extras < 1) {
            throw new IllegalArgumentException("Wide and no-ball deliveries must award at least one extra");
        }
    }

    public boolean legalDelivery() {
        return extraType == ExtraType.NONE;
    }

    public int totalRuns() {
        return runsScored + extras;
    }
}
