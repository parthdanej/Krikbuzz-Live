package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.LeaderboardEntry;
import com.krikbuzz.live.dto.PredictionRequest;
import com.krikbuzz.live.dto.PredictionResponse;
import com.krikbuzz.live.service.PredictionService;
import jakarta.validation.Valid;
import org.springframework.lang.NonNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping("/predictions")
    @ResponseStatus(HttpStatus.CREATED)
    public PredictionResponse createPrediction(
            @PathVariable @NonNull String id,
            @AuthenticationPrincipal @NonNull UUID userId,
            @Valid @RequestBody PredictionRequest request) {
        return predictionService.predictNextOver(id, userId, request);
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardEntry> getLeaderboard(@PathVariable @NonNull String id) {
        return predictionService.getLeaderboard(id);
    }
}
