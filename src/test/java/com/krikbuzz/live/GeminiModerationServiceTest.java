package com.krikbuzz.live;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.exception.ChatModerationRejectedException;
import com.krikbuzz.live.exception.ChatModerationUnavailableException;
import com.krikbuzz.live.service.GeminiApiClient;
import com.krikbuzz.live.service.GeminiModerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.TOO_MANY_REQUESTS;
import static java.util.Objects.requireNonNull;

class GeminiModerationServiceTest {

    private static final String MODERATION_URI =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";

    private MockRestServiceServer server;
    private GeminiModerationService moderationService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com/v1beta");
        server = MockRestServiceServer.bindTo(builder).build();
        moderationService = new GeminiModerationService(
                new GeminiApiClient(builder.build(), new ObjectMapper(), "test-key", "gemini-2.5-flash"));
    }

    @Test
    void allowsOnlyAnExplicitGeminiApproval() {
        server.expect(requestTo(MODERATION_URI))
                .andExpect(method(requireNonNull(HttpMethod.POST)))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{\\"allowed\\":true}"}]},
                        "finishReason":"STOP"}]}
                        """, MediaType.APPLICATION_JSON));

        moderationService.ensureAllowed("Great over!");

        server.verify();
    }

    @Test
    void rejectsContentGeminiFlagsAsUnsafe() {
        server.expect(requestTo(MODERATION_URI))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{\\"allowed\\":false}"}]},
                        "finishReason":"STOP"}]}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(ChatModerationRejectedException.class,
                () -> moderationService.ensureAllowed("abusive content"));
        server.verify();
    }

    @Test
    void treatsGeminiSafetyBlocksAsModerationRejections() {
        server.expect(requestTo(MODERATION_URI))
                .andRespond(withSuccess("""
                        {"promptFeedback":{"blockReason":"SAFETY"}}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(ChatModerationRejectedException.class,
                () -> moderationService.ensureAllowed("unsafe message"));
        server.verify();
    }

    @Test
    void failsClosedWhenGeminiReturnsAnError() {
        server.expect(requestTo(MODERATION_URI))
                .andRespond(withStatus(BAD_GATEWAY));

        assertThrows(ChatModerationUnavailableException.class,
                () -> moderationService.ensureAllowed("Great over!"));
        server.verify();
    }

    @Test
    void treatsGeminiRateLimitsAsUnavailableAndDoesNotExposeTheApiKey() {
        server.expect(requestTo(MODERATION_URI))
                .andRespond(withStatus(TOO_MANY_REQUESTS)
                        .body("{\"error\":{\"message\":\"quota exceeded\"}}"));

        ChatModerationUnavailableException exception = assertThrows(
                ChatModerationUnavailableException.class,
                () -> moderationService.ensureAllowed("Great over!"));

        assertFalse(exception.getMessage().contains("test-key"));
        server.verify();
    }

    @Test
    void failsClosedWhenGeminiReturnsNoExplicitVerdict() {
        server.expect(requestTo(MODERATION_URI))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"{}"}]},"finishReason":"STOP"}]}
                        """, MediaType.APPLICATION_JSON));

        assertThrows(ChatModerationUnavailableException.class,
                () -> moderationService.ensureAllowed("Great over!"));
        server.verify();
    }

    @Test
    void missingApiKeyFailsClosedWithoutCallingGemini() {
        GeminiModerationService unavailableService = new GeminiModerationService(new GeminiApiClient(
                RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta").build(),
                new ObjectMapper(),
                "",
                "gemini-2.5-flash"));

        assertThrows(ChatModerationUnavailableException.class,
                () -> unavailableService.ensureAllowed("Great over!"));
        server.verify();
    }
}
