package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.ChatMessageResponse;
import com.krikbuzz.live.dto.ChatRequest;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Objects;
import java.util.UUID;

@Service
public class ChatService {

    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final RedisChatRateLimiter rateLimiter;
    private final GeminiModerationService moderationService;
    private final ChatMessagePersistenceService persistenceService;

    public ChatService(
            MatchRepository matchRepository,
            UserRepository userRepository,
            RedisChatRateLimiter rateLimiter,
            GeminiModerationService moderationService,
            ChatMessagePersistenceService persistenceService) {
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.rateLimiter = rateLimiter;
        this.moderationService = moderationService;
        this.persistenceService = persistenceService;
    }

    public ChatMessageResponse sendMessage(String matchIdentifier, UUID userId, ChatRequest request) {
        Match match = matchRepository.findByMatchKey(matchIdentifier)
                .or(() -> parseUuid(matchIdentifier).flatMap(matchRepository::findById))
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchIdentifier));
        User user = userRepository.findById(Objects.requireNonNull(userId))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String message = request.message().trim();

        rateLimiter.check(userId);
        moderationService.ensureAllowed(message);
        return persistenceService.store(match, user, message);
    }

    private Optional<UUID> parseUuid(String value) {
        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
