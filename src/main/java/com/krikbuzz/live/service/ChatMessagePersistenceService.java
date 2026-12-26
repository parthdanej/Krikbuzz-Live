package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.ChatMessageResponse;
import com.krikbuzz.live.entity.ChatMessage;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.ChatMessageRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatMessagePersistenceService {

    private final ChatMessageRepository chatMessageRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ChatMessagePersistenceService(
            ChatMessageRepository chatMessageRepository,
            ApplicationEventPublisher eventPublisher) {
        this.chatMessageRepository = chatMessageRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ChatMessageResponse store(Match match, User user, String message) {
        ChatMessage savedMessage = chatMessageRepository.saveAndFlush(new ChatMessage(user, match, message));
        ChatMessageResponse response = ChatMessageResponse.from(savedMessage);
        eventPublisher.publishEvent(new ChatMessageStoredEvent(match.getMatchKey(), response));
        return response;
    }
}
