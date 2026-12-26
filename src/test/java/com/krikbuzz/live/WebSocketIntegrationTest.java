package com.krikbuzz.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.ChatMessageRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.exception.GeminiProviderUnavailableException;
import com.krikbuzz.live.service.GeminiApiClient;
import com.krikbuzz.live.service.MatchEngineService;
import com.krikbuzz.live.service.GeminiModerationService;
import com.krikbuzz.live.service.RedisChatRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:krikbuzz_websocket_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
                "app.jwt.secret=test-secret-key-that-is-at-least-thirty-two-bytes",
                "app.simulation.scheduler-enabled=false"
        })
class WebSocketIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private MatchEngineService matchEngineService;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private RedisChatRateLimiter rateLimiter;

    @MockitoBean
    private GeminiModerationService moderationService;

    @MockitoBean
    private GeminiApiClient geminiApiClient;

    @Autowired
    private ObjectMapper objectMapper;

    private HttpClient httpClient;

    @BeforeEach
    void resetDeliveries() {
        ballRepository.deleteAll();
        chatMessageRepository.deleteAll();
        httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        doThrow(new GeminiProviderUnavailableException())
                .when(geminiApiClient).generateStructured(anyString(), anyString(), anyMap(), anyInt());
    }

    @Test
    @Timeout(15)
    void broadcastsEveryNewDeliveryToMultipleClientsInSequenceWithinOneSecond() throws Exception {
        try (TestClient first = connect("demo", 0); TestClient second = connect("demo", 0)) {
            long start = System.nanoTime();
            matchEngineService.simulateNextDelivery("demo");
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

            assertEquals(1, receive(first).get("seq").asLong());
            assertEquals(1, receive(second).get("seq").asLong());
            assertTrue(elapsedMillis < 1_000, "Live broadcast took " + elapsedMillis + " ms");

            matchEngineService.simulateNextDelivery("demo");
            assertEquals(2, receive(first).get("seq").asLong());
            assertEquals(2, receive(second).get("seq").asLong());
            assertNull(first.messages.poll(150, TimeUnit.MILLISECONDS));
            assertNull(second.messages.poll(150, TimeUnit.MILLISECONDS));
        }
    }

    @Test
    @Timeout(20)
    void broadcastsEveryNewDeliveryToFiftyClientsWithinOneSecond() throws Exception {
        List<TestClient> clients = new ArrayList<>();
        try {
            for (int index = 0; index < 50; index++) {
                clients.add(connect("demo", 0));
            }

            long start = System.nanoTime();
            matchEngineService.simulateNextDelivery("demo");
            long deadline = start + TimeUnit.SECONDS.toNanos(1);

            for (TestClient client : clients) {
                long remaining = deadline - System.nanoTime();
                assertTrue(remaining > 0, "Broadcast exceeded one second");
                String text = client.messages.poll(remaining, TimeUnit.NANOSECONDS);
                assertNotNull(text, "A connected client did not receive the ball within one second");
                JsonNode event = objectMapper.readTree(text);
                assertEquals("ball", event.path("type").asText());
                assertEquals(1, event.path("seq").asLong());
            }
        } finally {
            clients.forEach(TestClient::close);
        }
    }

    @Test
    @Timeout(15)
    void storesAndBroadcastsCommentaryAfterTheBallEvenWhenGeminiIsUnavailable() throws Exception {
        try (TestClient client = connect("demo", 0)) {
            var delivery = matchEngineService.simulateNextDelivery("demo");

            assertEquals(1, delivery.sequence());
            assertEquals(1, ballRepository.count());
            assertEquals("ball", receiveEvent(client).path("type").asText());
            verify(geminiApiClient, timeout(2_000))
                    .generateStructured(anyString(), anyString(), anyMap(), anyInt());
            assertEquals(delivery.runsScored() + delivery.extras(),
                    matchEngineService.listMatches().stream()
                            .filter(summary -> "demo".equals(summary.id()))
                            .findFirst()
                            .orElseThrow()
                            .runs());
            assertEquals(delivery.commentary(), ballRepository
                    .findByMatchIdOrderBySequenceNumberAsc(
                            matchRepository.findByMatchKey("demo").orElseThrow().getId())
                    .get(0).getCommentary());
        }
    }

    @Test
    @Timeout(15)
    void broadcastsAndPersistsGeneratedCommentaryAsASeparateUpdate() throws Exception {
        doReturn(objectMapper.readTree("{\"commentary\":\"A crisp drive races away.\"}"))
                .when(geminiApiClient).generateStructured(anyString(), anyString(), anyMap(), anyInt());

        try (TestClient client = connect("demo", 0)) {
            matchEngineService.simulateNextDelivery("demo");

            JsonNode ballEvent = receiveEvent(client);
            assertEquals("ball", ballEvent.path("type").asText());
            JsonNode commentaryEvent = receiveEvent(client);
            assertEquals("commentary", commentaryEvent.path("type").asText());
            assertEquals(1, commentaryEvent.path("seq").asLong());
            assertEquals("A crisp drive races away.", commentaryEvent.path("commentary").asText());
            assertEquals("A crisp drive races away.",
                    ballRepository.findByMatchIdOrderBySequenceNumberAsc(
                                    matchRepository.findByMatchKey("demo").orElseThrow().getId())
                            .getFirst().getCommentary());

            ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
            verify(geminiApiClient).generateStructured(anyString(), prompt.capture(), anyMap(), anyInt());
            JsonNode suppliedDelivery = objectMapper.readTree(prompt.getValue()).path("delivery");
            assertTrue(suppliedDelivery.has("runsScored"));
            assertTrue(suppliedDelivery.has("wicket"));
            assertTrue(suppliedDelivery.has("batsman"));
            assertTrue(suppliedDelivery.has("bowler"));
            assertFalse(suppliedDelivery.has("commentary"));
        }
    }

    @Test
    @Timeout(15)
    void broadcastsPersistedChatMessagesToMatchRoom() throws Exception {
        User fan = userRepository.saveAndFlush(
                new User("chat-ws@example.com", "chatwsfan", "test-password-hash", Role.FAN));
        String token = jwtService.generateToken(fan.getId(), fan.getRole());

        try (TestClient client = connect("demo", 0)) {
            HttpResponse<String> response = submitChat(token, "Let's go!");

            assertEquals(201, response.statusCode());
            assertEquals(1, chatMessageRepository.count());
            JsonNode event = receiveEvent(client);
            assertEquals("chat", event.path("type").asText());
            assertEquals("Let's go!", event.path("message").path("message").asText());
            assertEquals("chatwsfan", event.path("message").path("username").asText());
        }
    }

    @Test
    @Timeout(15)
    void rejectedChatMessagesAreNotBroadcast() throws Exception {
        User fan = userRepository.saveAndFlush(
                new User("chat-rejected-ws@example.com", "rejectedwsfan", "test-password-hash", Role.FAN));
        String token = jwtService.generateToken(fan.getId(), fan.getRole());
        doThrow(new com.krikbuzz.live.exception.ChatModerationRejectedException())
                .when(moderationService).ensureAllowed("blocked message");

        try (TestClient client = connect("demo", 0)) {
            HttpResponse<String> response = submitChat(token, "blocked message");

            assertEquals(422, response.statusCode());
            assertEquals(0, chatMessageRepository.count());
            assertNull(client.messages.poll(150, TimeUnit.MILLISECONDS));
        }
    }

    @Test
    @Timeout(15)
    void replaysMissedDeliveriesInAscendingOrderAndReconnectsFromLastSequence() throws Exception {
        matchEngineService.simulateNextDelivery("demo");
        matchEngineService.simulateNextDelivery("demo");
        matchEngineService.simulateNextDelivery("demo");

        try (TestClient replayClient = connect("demo", 0)) {
            for (long expectedSequence = 1; expectedSequence <= 3; expectedSequence++) {
                JsonNode event = receive(replayClient);
                assertEquals("ball", event.get("type").asText());
                assertEquals(expectedSequence, event.get("seq").asLong());
            }
        }

        try (TestClient disconnected = connect("demo", 3)) {
            matchEngineService.simulateNextDelivery("demo");
            assertEquals(4, receive(disconnected).get("seq").asLong());
            disconnected.close();
            matchEngineService.simulateNextDelivery("demo");

            try (TestClient reconnected = connect("demo", 4)) {
                JsonNode event = receive(reconnected);
                assertEquals(5, event.get("seq").asLong());
                assertNull(reconnected.messages.poll(150, TimeUnit.MILLISECONDS));
            }
        }
    }

    @Test
    @Timeout(15)
    void isolatesMultipleMatchRoomsAndReplaysWithoutGapsWhenLiveCommitRacesReplay() throws Exception {
        Match otherMatch = matchRepository.saveAndFlush(new Match("other-demo", "North", "South"));
        try (TestClient demoClient = connect("demo", 0);
             TestClient otherClient = connect("other-demo", 0)) {
            matchEngineService.simulateNextDelivery("demo");
            matchEngineService.simulateNextDelivery("other-demo");

            JsonNode demoEvent = receive(demoClient);
            JsonNode otherEvent = receive(otherClient);
            assertEquals(1, demoEvent.get("seq").asLong());
            assertEquals(1, otherEvent.get("seq").asLong());

            matchEngineService.simulateNextDelivery("demo");
            assertEquals(2, receive(demoClient).get("seq").asLong());
            assertNull(otherClient.messages.poll(150, TimeUnit.MILLISECONDS));
            assertEquals(1, ballRepository.findByMatchIdOrderBySequenceNumberAsc(otherMatch.getId()).size());

            ExecutorService executor = Executors.newFixedThreadPool(2);
            CountDownLatch start = new CountDownLatch(1);
            Future<TestClient> connectingClient = executor.submit(() -> {
                awaitStart(start);
                return connect("demo", 2);
            });
            Future<?> newDeliveries = executor.submit(() -> {
                awaitStart(start);
                for (int i = 0; i < 10; i++) {
                    matchEngineService.simulateNextDelivery("demo");
                }
            });
            start.countDown();
            try (TestClient racingClient = connectingClient.get(5, TimeUnit.SECONDS)) {
                newDeliveries.get(5, TimeUnit.SECONDS);
                for (long expectedSequence = 3; expectedSequence <= 12; expectedSequence++) {
                    assertEquals(expectedSequence, receive(racingClient).get("seq").asLong());
                }
                assertNull(racingClient.messages.poll(150, TimeUnit.MILLISECONDS));
            } finally {
                executor.shutdownNow();
            }
        }
    }

    private TestClient connect(String matchId, long since) {
        TestClient listener = new TestClient();
        URI uri = URI.create("ws://localhost:" + port + "/ws?matchId=" + matchId + "&since=" + since);
        httpClient.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .buildAsync(uri, listener)
                .orTimeout(5, TimeUnit.SECONDS)
                .join();
        return listener;
    }

    private JsonNode receive(TestClient client) throws Exception {
        JsonNode event = receiveEvent(client);
        assertEquals("ball", event.get("type").asText());
        assertTrue(event.get("seq").asLong() > 0);
        return event;
    }

    private JsonNode receiveEvent(TestClient client) throws Exception {
        String text = client.messages.poll(2, TimeUnit.SECONDS);
        assertNotNull(text, "Timed out waiting for a WebSocket event");
        return objectMapper.readTree(text);
    }

    private HttpResponse<String> submitChat(String token, String message) throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of("message", message));
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + "/api/matches/demo/chat"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private void awaitStart(CountDownLatch start) {
        try {
            start.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while starting WebSocket replay race", exception);
        }
    }

    private static final class TestClient implements WebSocket.Listener, AutoCloseable {

        private final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        private final StringBuilder fragments = new StringBuilder();
        private volatile WebSocket webSocket;

        @Override
        public void onOpen(WebSocket webSocket) {
            this.webSocket = webSocket;
            webSocket.request(1);
        }

        @Override
        public CompletableFuture<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            fragments.append(data);
            if (last) {
                messages.add(fragments.toString());
                fragments.setLength(0);
            }
            webSocket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            messages.offer("WEBSOCKET_ERROR: " + error.getMessage());
        }

        @Override
        public void close() {
            WebSocket socket = webSocket;
            if (socket != null && !socket.isInputClosed()) {
                socket.sendClose(WebSocket.NORMAL_CLOSURE, "test complete")
                        .orTimeout(2, TimeUnit.SECONDS)
                        .exceptionally(error -> null);
            }
        }
    }
}
