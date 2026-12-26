package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.ChatMessageResponse;

import java.util.Objects;

public record ChatMessageStoredEvent(String matchKey, ChatMessageResponse message) {

    public ChatMessageStoredEvent {
        Objects.requireNonNull(matchKey);
        Objects.requireNonNull(message);
    }
}
