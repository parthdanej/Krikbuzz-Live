package com.krikbuzz.live.websocket;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import java.util.Objects;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final MatchRoomWebSocketHandler matchRoomWebSocketHandler;
    private final String allowedOrigin;

    public WebSocketConfig(
            MatchRoomWebSocketHandler matchRoomWebSocketHandler,
            @Value("${app.cors.allowed-origin}") String allowedOrigin) {
        this.matchRoomWebSocketHandler = matchRoomWebSocketHandler;
        this.allowedOrigin = allowedOrigin;
    }

    @Override
    public void registerWebSocketHandlers(@NonNull WebSocketHandlerRegistry registry) {
        registry.addHandler(Objects.requireNonNull(matchRoomWebSocketHandler), "/ws")
                .setAllowedOrigins(allowedOrigin);
    }
}
