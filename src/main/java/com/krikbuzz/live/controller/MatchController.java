package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.dto.BallListResponse;
import com.krikbuzz.live.dto.MatchSummary;
import com.krikbuzz.live.service.MatchEngineService;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.lang.NonNull;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchEngineService matchEngineService;

    public MatchController(MatchEngineService matchEngineService) {
        this.matchEngineService = matchEngineService;
    }

    @GetMapping
    public List<MatchSummary> listMatches() {
        return matchEngineService.listMatches();
    }

    @GetMapping("/{id}/balls")
    public BallListResponse getBalls(
            @PathVariable @NonNull String id,
            @RequestParam(defaultValue = "0") @PositiveOrZero long since) {
        return new BallListResponse(matchEngineService.getBalls(id, since));
    }

    @PostMapping("/{id}/simulate")
    public MatchSummary enableSimulation(@PathVariable @NonNull String id) {
        return matchEngineService.enableSimulation(id);
    }
}
