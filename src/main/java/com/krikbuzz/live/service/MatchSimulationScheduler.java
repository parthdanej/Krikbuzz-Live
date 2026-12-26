package com.krikbuzz.live.service;

import com.krikbuzz.live.repository.MatchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.simulation.scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class MatchSimulationScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(MatchSimulationScheduler.class);

    private final MatchRepository matchRepository;
    private final MatchEngineService matchEngineService;

    public MatchSimulationScheduler(MatchRepository matchRepository, MatchEngineService matchEngineService) {
        this.matchRepository = matchRepository;
        this.matchEngineService = matchEngineService;
    }

    @Scheduled(fixedDelayString = "${app.simulation.interval-ms:3000}")
    public void simulateEnabledMatches() {
        matchRepository.findBySimulationEnabledTrue().forEach(match -> {
            try {
                matchEngineService.simulateNextDelivery(match.getMatchKey());
            } catch (RuntimeException exception) {
                LOGGER.error("Unable to simulate next delivery for match {}", match.getMatchKey(), exception);
            }
        });
    }
}
