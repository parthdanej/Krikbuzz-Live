package com.krikbuzz.live.service;

public record BallCommentaryStoredEvent(String matchKey, long sequence, String commentary) {
}
