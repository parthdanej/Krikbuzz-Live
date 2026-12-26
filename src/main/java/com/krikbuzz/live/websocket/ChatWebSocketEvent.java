package com.krikbuzz.live.websocket;

import com.krikbuzz.live.dto.ChatMessageResponse;

public record ChatWebSocketEvent(String type, ChatMessageResponse message) {

    public static ChatWebSocketEvent from(ChatMessageResponse message) {
        return new ChatWebSocketEvent("chat", message);
    }
}
