package com.krikbuzz.live.websocket;

public record CommentaryWebSocketEvent(String type, long seq, String commentary) {

    public static CommentaryWebSocketEvent from(long sequence, String commentary) {
        return new CommentaryWebSocketEvent("commentary", sequence, commentary);
    }
}
