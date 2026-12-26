package com.krikbuzz.live.service;

import java.util.Optional;

public record MatchStatistics(
        int totalRuns,
        int wickets,
        int legalBalls,
        Optional<TopScorer> topScorer) {

    public String overs() {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public record TopScorer(String batsman, int runs) {
    }
}
