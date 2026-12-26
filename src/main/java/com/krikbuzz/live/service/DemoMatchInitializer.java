package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.MatchStatus;
import com.krikbuzz.live.repository.MatchRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class DemoMatchInitializer implements ApplicationRunner {

    private final MatchRepository matchRepository;

    public DemoMatchInitializer(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Match demo = matchRepository.findByMatchKey("demo").orElse(null);
        if (demo != null) {
            demo.setHomeTeam("India");
            demo.setAwayTeam("Australia");
            matchRepository.save(demo);
            return;
        }

        demo = new Match("demo", "India", "Australia");
        demo.setStatus(MatchStatus.LIVE);
        demo.setStartedAt(Instant.now());
        demo.setSimulationEnabled(true);
        matchRepository.save(demo);
    }
}
