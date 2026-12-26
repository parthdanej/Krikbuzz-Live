package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.AskMatchRequest;
import com.krikbuzz.live.dto.AskMatchResponse;
import com.krikbuzz.live.service.AskMatchService;
import jakarta.validation.Valid;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matches/{id}")
public class AskMatchController {

    private final AskMatchService askMatchService;

    public AskMatchController(AskMatchService askMatchService) {
        this.askMatchService = askMatchService;
    }

    @PostMapping("/ask")
    public AskMatchResponse ask(
            @PathVariable @NonNull String id,
            @Valid @RequestBody AskMatchRequest request) {
        return askMatchService.ask(id, request.question());
    }
}
