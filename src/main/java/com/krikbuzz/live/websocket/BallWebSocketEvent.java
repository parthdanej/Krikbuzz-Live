package com.krikbuzz.live.websocket;

import com.krikbuzz.live.dto.BallResponse;

public record BallWebSocketEvent(String type, long seq, BallResponse ball) {

    public static BallWebSocketEvent from(BallResponse ball) {
        return new BallWebSocketEvent("ball", ball.sequence(), ball);
    }
}
