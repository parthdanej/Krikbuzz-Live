package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.ChatMessageResponse;
import com.krikbuzz.live.dto.ChatRequest;
import com.krikbuzz.live.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.lang.NonNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/matches/{id}")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/chat")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatMessageResponse sendMessage(
            @PathVariable @NonNull String id,
            @AuthenticationPrincipal @NonNull UUID userId,
            @Valid @RequestBody ChatRequest request) {
        return chatService.sendMessage(id, userId, request);
    }
}
