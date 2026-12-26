package com.krikbuzz.live.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.exception.GeminiContentBlockedException;
import com.krikbuzz.live.exception.GeminiProviderUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class GeminiApiClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(GeminiApiClient.class);
    private static final Set<String> BLOCKED_FINISH_REASONS =
            Set.of("SAFETY", "BLOCKLIST", "PROHIBITED_CONTENT");

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public GeminiApiClient(
            RestClient geminiRestClient,
            ObjectMapper objectMapper,
            @Value("${app.gemini.api-key:}") String apiKey,
            @Value("${app.gemini.model:gemini-2.5-flash}") String model) {
        this.restClient = geminiRestClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    public JsonNode generateStructured(
            String systemInstruction,
            String prompt,
            Map<String, Object> responseSchema,
            int maxOutputTokens) {
        if (apiKey.isBlank()) {
            throw new GeminiProviderUnavailableException();
        }
        if (maxOutputTokens < 1) {
            throw new IllegalArgumentException("maxOutputTokens must be positive");
        }

        JsonNode response;
        try {
            response = restClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/models/{model}:generateContent")
                            .build(model))
                    .header("x-goog-api-key", apiKey)
                    .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                    .body(Objects.requireNonNull(requestBody(
                            systemInstruction, prompt, responseSchema, maxOutputTokens)))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException exception) {
            LOGGER.warn("Gemini request failed ({})", exception.getClass().getSimpleName());
            throw new GeminiProviderUnavailableException(exception);
        }

        if (response == null) {
            throw new GeminiProviderUnavailableException(
                    new IllegalStateException("Gemini returned an empty response"));
        }
        JsonNode blockReason = response.path("promptFeedback").path("blockReason");
        if (blockReason.isTextual() && !blockReason.asText().isBlank()) {
            throw new GeminiContentBlockedException();
        }
        if (!blockReason.isMissingNode() && !blockReason.isNull() && !blockReason.isTextual()) {
            throw new GeminiProviderUnavailableException(
                    new IllegalStateException("Gemini returned an invalid moderation status"));
        }

        JsonNode candidate = response.path("candidates").path(0);
        String finishReason = candidate.path("finishReason").asText();
        if (BLOCKED_FINISH_REASONS.contains(finishReason)) {
            throw new GeminiContentBlockedException();
        }
        if (!"STOP".equals(finishReason)) {
            throw new GeminiProviderUnavailableException(
                    new IllegalStateException("Gemini returned an incomplete response"));
        }
        String generatedJson = candidate.path("content").path("parts").path(0).path("text").asText();
        if (generatedJson.isBlank()) {
            throw new GeminiProviderUnavailableException(
                    new IllegalStateException("Gemini returned no structured response"));
        }

        try {
            JsonNode result = objectMapper.readTree(generatedJson);
            if (!result.isObject()) {
                throw new GeminiProviderUnavailableException(
                        new IllegalStateException("Gemini returned a non-object response"));
            }
            return result;
        } catch (JsonProcessingException exception) {
            throw new GeminiProviderUnavailableException(exception);
        }
    }

    private Map<String, Object> requestBody(
            String systemInstruction,
            String prompt,
            Map<String, Object> responseSchema,
            int maxOutputTokens) {
        return Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))),
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "temperature", 0,
                        "maxOutputTokens", maxOutputTokens,
                        "responseMimeType", "application/json",
                        "responseSchema", responseSchema),
                "safetySettings", List.of(
                        safetySetting("HARM_CATEGORY_HARASSMENT"),
                        safetySetting("HARM_CATEGORY_HATE_SPEECH"),
                        safetySetting("HARM_CATEGORY_SEXUALLY_EXPLICIT"),
                        safetySetting("HARM_CATEGORY_DANGEROUS_CONTENT")));
    }

    private Map<String, String> safetySetting(String category) {
        return Map.of("category", category, "threshold", "BLOCK_MEDIUM_AND_ABOVE");
    }
}
