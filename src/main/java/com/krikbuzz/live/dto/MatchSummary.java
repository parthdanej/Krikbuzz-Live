package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.MatchStatus;

import java.math.BigDecimal;

public record MatchSummary(
        String id,
        String homeTeam,
        String awayTeam,
        MatchStatus status,
        int innings,
        String battingTeam,
        int runs,
        int wickets,
        String overs,
        BigDecimal runRate,
        long lastSequence,
        boolean simulationEnabled) {
}
