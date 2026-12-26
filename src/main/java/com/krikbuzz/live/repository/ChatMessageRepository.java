package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findByMatchIdOrderByCreatedAtAsc(UUID matchId);
}