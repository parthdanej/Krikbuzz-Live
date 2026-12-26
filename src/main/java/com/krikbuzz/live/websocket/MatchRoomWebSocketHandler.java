package com.krikbuzz.live.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.dto.ChatMessageResponse;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.service.BallCommentaryStoredEvent;
import com.krikbuzz.live.service.BallStoredEvent;
import com.krikbuzz.live.service.ChatMessageStoredEvent;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MatchRoomWebSocketHandler extends TextWebSocketHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(MatchRoomWebSocketHandler.class);

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final ObjectMapper objectMapper;
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();

    public MatchRoomWebSocketHandler(
            MatchRepository matchRepository, BallRepository ballRepository, ObjectMapper objectMapper) {
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) throws IOException {
        try {
            ConnectionRequest request = parseRequest(session);
            Match match = matchRepository.findByMatchKey(request.matchId())
                    .or(() -> parseUuid(request.matchId()).flatMap(matchRepository::findById))
                    .orElseThrow(() -> new ResourceNotFoundException("Match not found"));
            String roomKey = match.getMatchKey();
            Room room = rooms.computeIfAbsent(roomKey, ignored -> new Room(match));
            synchronized (room) {
                List<Ball> replay = ballRepository.findByMatchIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                        match.getId(), request.since());
                var latest = ballRepository.findTopByMatchIdOrderBySequenceNumberDesc(match.getId());
                long latestSequence = latest.isPresent()
                        ? Objects.requireNonNull(latest.get().getSequenceNumber())
                        : 0L;
                Client client = new Client(Math.min(request.since(), latestSequence));
                for (Ball ball : replay) {
                    if (ball.getSequenceNumber() <= client.lastSequence) {
                        continue;
                    }
                    if (!send(session, ball)) {
                        closeSession(session, CloseStatus.SERVER_ERROR);
                        return;
                    }
                    client.lastSequence = ball.getSequenceNumber();
                }
                room.clients.put(session, client);
            }
        } catch (IllegalArgumentException | ResourceNotFoundException exception) {
            LOGGER.debug("Rejecting WebSocket connection {}: {}", session.getId(), exception.getMessage());
            closeSession(session, CloseStatus.BAD_DATA);
        }
    }

    @Order(Ordered.HIGHEST_PRECEDENCE)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBallStored(BallStoredEvent event) {
        Room room = rooms.get(event.matchKey());
        if (room == null) {
            return;
        }
        synchronized (room) {
            if (room.clients.isEmpty()) {
                return;
            }
            long firstMissingSequence = room.clients.values().stream()
                    .mapToLong(client -> client.lastSequence)
                    .min()
                    .orElse(Long.MAX_VALUE);
            List<Ball> missed = ballRepository
                    .findByMatchIdAndSequenceNumberGreaterThanOrderBySequenceNumberAsc(
                            room.match.getId(), firstMissingSequence);

            for (WebSocketSession session : new ArrayList<>(room.clients.keySet())) {
                Client client = room.clients.get(session);
                if (client == null || !session.isOpen()) {
                    room.clients.remove(session);
                    continue;
                }
                for (Ball ball : missed) {
                    if (ball.getSequenceNumber() <= client.lastSequence) {
                        continue;
                    }
                    if (!send(session, ball)) {
                        room.clients.remove(session);
                        closeSession(session, CloseStatus.SERVER_ERROR);
                        break;
                    }
                    client.lastSequence = ball.getSequenceNumber();
                }
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCommentaryStored(BallCommentaryStoredEvent event) {
        Room room = rooms.get(event.matchKey());
        if (room == null) {
            return;
        }
        synchronized (room) {
            for (WebSocketSession session : new ArrayList<>(room.clients.keySet())) {
                if (!session.isOpen()) {
                    room.clients.remove(session);
                    continue;
                }
                if (!sendCommentary(session, event)) {
                    room.clients.remove(session);
                    closeSession(session, CloseStatus.SERVER_ERROR);
                }
            }
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChatMessageStored(ChatMessageStoredEvent event) {
        Room room = rooms.get(event.matchKey());
        if (room == null) {
            return;
        }
        synchronized (room) {
            for (WebSocketSession session : new ArrayList<>(room.clients.keySet())) {
                if (!session.isOpen()) {
                    room.clients.remove(session);
                    continue;
                }
                if (!sendChat(session, event.message())) {
                    room.clients.remove(session);
                    closeSession(session, CloseStatus.SERVER_ERROR);
                }
            }
        }
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) {
        removeSession(session);
    }

    @Override
    public void handleTransportError(@NonNull WebSocketSession session, @NonNull Throwable exception) {
        LOGGER.warn("WebSocket transport error for session {}", session.getId(), exception);
        removeSession(session);
        closeSession(session, CloseStatus.SERVER_ERROR);
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message)
            throws IOException {
        closeSession(session, CloseStatus.NOT_ACCEPTABLE.withReason("This endpoint only streams ball events"));
    }

    private boolean send(WebSocketSession session, Ball ball) {
        try {
            BallWebSocketEvent event = BallWebSocketEvent.from(BallResponse.from(ball));
            session.sendMessage(new TextMessage(Objects.requireNonNull(objectMapper.writeValueAsString(event))));
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("Unable to send ball {} to WebSocket session {}", ball.getSequenceNumber(), session.getId(),
                    exception);
            return false;
        }
    }

    private boolean sendChat(WebSocketSession session, ChatMessageResponse message) {
        try {
            ChatWebSocketEvent event = ChatWebSocketEvent.from(message);
            session.sendMessage(new TextMessage(Objects.requireNonNull(objectMapper.writeValueAsString(event))));
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("Unable to send chat message to WebSocket session {}", session.getId(), exception);
            return false;
        }
    }

    private boolean sendCommentary(WebSocketSession session, BallCommentaryStoredEvent commentary) {
        try {
            CommentaryWebSocketEvent event = CommentaryWebSocketEvent.from(
                    commentary.sequence(), commentary.commentary());
            session.sendMessage(new TextMessage(Objects.requireNonNull(objectMapper.writeValueAsString(event))));
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("Unable to send commentary update to WebSocket session {}", session.getId(), exception);
            return false;
        }
    }

    private ConnectionRequest parseRequest(WebSocketSession session) {
        var uri = session.getUri();
        if (uri == null) {
            throw new IllegalArgumentException("WebSocket request URI is missing");
        }
        String query = uri.getRawQuery();
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("matchId query parameter is required");
        }
        String matchId = null;
        long since = 0;
        for (String parameter : query.split("&")) {
            String[] parts = parameter.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length == 2 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            if ("matchId".equals(key)) {
                matchId = value;
            } else if ("since".equals(key)) {
                since = Long.parseLong(value);
            }
        }
        if (matchId == null || matchId.isBlank() || since < 0) {
            throw new IllegalArgumentException("Valid matchId and non-negative since parameters are required");
        }
        return new ConnectionRequest(matchId, since);
    }

    private java.util.Optional<java.util.UUID> parseUuid(String value) {
        try {
            return java.util.Optional.of(java.util.UUID.fromString(value));
        } catch (IllegalArgumentException exception) {
            return java.util.Optional.empty();
        }
    }

    private void removeSession(WebSocketSession session) {
        rooms.values().forEach(room -> {
            synchronized (room) {
                room.clients.remove(session);
            }
        });
    }

    private void closeSession(WebSocketSession session, CloseStatus status) {
        try {
            if (session.isOpen()) {
                session.close(Objects.requireNonNull(status));
            }
        } catch (IOException exception) {
            LOGGER.debug("Unable to close WebSocket session {}", session.getId(), exception);
        }
    }

    private record ConnectionRequest(String matchId, long since) {
    }

    private static final class Client {
        private long lastSequence;

        private Client(long lastSequence) {
            this.lastSequence = lastSequence;
        }
    }

    private static final class Room {
        private final Match match;
        private final Map<WebSocketSession, Client> clients = new ConcurrentHashMap<>();

        private Room(Match match) {
            this.match = match;
        }
    }
}
