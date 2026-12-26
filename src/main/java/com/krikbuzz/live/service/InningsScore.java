package com.krikbuzz.live.service;

import java.math.BigDecimal;

public record InningsScore(
        int inningsNumber,
        int runs,
        int wickets,
        int legalBalls,
        String overs,
        BigDecimal runRate) {
}
