package com.krikbuzz.live.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum RunsBucket {
    ZERO_TO_FIVE("0-5"),
    SIX_TO_TEN("6-10"),
    ELEVEN_PLUS("11+");

    private final String label;

    RunsBucket(String label) {
        this.label = label;
    }

    @JsonValue
    public String label() {
        return label;
    }

    @JsonCreator
    public static RunsBucket fromLabel(String label) {
        for (RunsBucket bucket : values()) {
            if (bucket.label.equals(label)) {
                return bucket;
            }
        }
        throw new IllegalArgumentException("Unsupported runs bucket: " + label);
    }

    public static RunsBucket forRuns(int runs) {
        if (runs <= 5) {
            return ZERO_TO_FIVE;
        }
        if (runs <= 10) {
            return SIX_TO_TEN;
        }
        return ELEVEN_PLUS;
    }

    public int pointsFor(RunsBucket actual) {
        if (this == actual) {
            return 10;
        }
        return Math.abs(ordinal() - actual.ordinal()) == 1 ? 3 : 0;
    }
}
