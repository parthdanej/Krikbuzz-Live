package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.ChatMessage;

import java.time.Instant;
import java.util.UUID;

public record ChatMessageResponse(
        UUID id,
        String matchId,
        UUID userId,
        String username,
        String message,
        Instant createdAt) {

    public static ChatMessageResponse from(ChatMessage chatMessage) {
        return new ChatMessageResponse(
                chatMessage.getId(),
                chatMessage.getMatch().getMatchKey(),
                chatMessage.getUser().getId(),
                chatMessage.getUser().getUsername(),
                chatMessage.getMessage(),
                chatMessage.getCreatedAt());
    }
}
