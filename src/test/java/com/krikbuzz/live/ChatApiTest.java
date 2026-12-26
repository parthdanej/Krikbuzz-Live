package com.krikbuzz.live;

import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.exception.ChatModerationRejectedException;
import com.krikbuzz.live.exception.ChatModerationUnavailableException;
import com.krikbuzz.live.exception.ChatRateLimitExceededException;
import com.krikbuzz.live.repository.ChatMessageRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.service.GeminiModerationService;
import com.krikbuzz.live.service.RedisChatRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Objects;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:krikbuzz_chat_api_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.jwt.secret=test-secret-key-that-is-at-least-thirty-two-bytes",
        "app.simulation.scheduler-enabled=false"
})
@AutoConfigureMockMvc
class ChatApiTest {

    @NonNull
    private static final MediaType JSON = Objects.requireNonNull(MediaType.APPLICATION_JSON);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private RedisChatRateLimiter rateLimiter;

    @MockitoBean
    private GeminiModerationService moderationService;

    @BeforeEach
    void clearMessages() {
        chatMessageRepository.deleteAll();
    }

    @Test
    void authenticatedFansCanSubmitAndPersistChatMessages() throws Exception {
        User fan = createUser("chat-fan@example.com", "chatfan", Role.FAN);
        String token = jwtService.generateToken(fan.getId(), fan.getRole());

        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("{\"message\":\"Great over!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.matchId").value("demo"))
                .andExpect(jsonPath("$.userId").value(fan.getId().toString()))
                .andExpect(jsonPath("$.username").value("chatfan"))
                .andExpect(jsonPath("$.message").value("Great over!"));

        var savedMessages = chatMessageRepository.findByMatchIdOrderByCreatedAtAsc(
                userMatchId());
        assertEquals(1, savedMessages.size());
        assertEquals("Great over!", savedMessages.getFirst().getMessage());
        verify(rateLimiter).check(fan.getId());
        verify(moderationService).ensureAllowed("Great over!");
    }

    @Test
    void acceptsContractChatTextAliasAndPersistsIt() throws Exception {
        User fan = createUser("chat-contract@example.com", "chatcontract", Role.FAN);
        String token = jwtService.generateToken(fan.getId(), fan.getRole());

        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("""
                                {"text":"Great innings!"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Great innings!"));

        assertEquals(1, chatMessageRepository.count());
        verify(moderationService).ensureAllowed("Great innings!");
    }

    @Test
    void onlyFansCanSubmitChatMessages() throws Exception {
        User admin = createUser("chat-admin@example.com", "chatadmin", Role.ADMIN);
        String token = jwtService.generateToken(admin.getId(), admin.getRole());

        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("{\"message\":\"Great over!\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/matches/demo/chat")
                        .contentType(JSON)
                        .content("{\"message\":\"Great over!\"}"))
                .andExpect(status().isUnauthorized());
        assertEquals(0, chatMessageRepository.count());
    }

    @Test
    void moderationRejectionsReturn422WithoutPersistingMessages() throws Exception {
        User fan = createUser("chat-blocked@example.com", "blockedfan", Role.FAN);
        String token = jwtService.generateToken(fan.getId(), fan.getRole());
        doThrow(new ChatModerationRejectedException())
                .when(moderationService).ensureAllowed("abusive message");

        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("{\"message\":\"abusive message\"}"))
                .andExpect(status().isUnprocessableEntity());

        assertEquals(0, chatMessageRepository.count());
    }

    @Test
    void rateLimitedRequestsReturn429BeforeModerationOrPersistence() throws Exception {
        User fan = createUser("chat-limited@example.com", "limitedfan", Role.FAN);
        String token = jwtService.generateToken(fan.getId(), fan.getRole());
        doThrow(new ChatRateLimitExceededException()).when(rateLimiter).check(fan.getId());

        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("{\"message\":\"Too many messages\"}"))
                .andExpect(status().isTooManyRequests());

        assertEquals(0, chatMessageRepository.count());
    }

    @Test
    void moderationProviderErrorsFailClosed() throws Exception {
        User fan = createUser("chat-provider-error@example.com", "providererror", Role.FAN);
        String token = jwtService.generateToken(fan.getId(), fan.getRole());
        doThrow(new ChatModerationUnavailableException())
                .when(moderationService).ensureAllowed("Check this message");

        mockMvc.perform(post("/api/matches/demo/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("{\"message\":\"Check this message\"}"))
                .andExpect(status().isServiceUnavailable());

        assertEquals(0, chatMessageRepository.count());
    }

    private User createUser(String email, String username, Role role) {
        return userRepository.saveAndFlush(new User(email, username, "test-password-hash", role));
    }

    private UUID userMatchId() {
        return matchRepository.findByMatchKey("demo").orElseThrow().getId();
    }
}
