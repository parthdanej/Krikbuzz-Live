package com.krikbuzz.live;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.service.MatchEngineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:krikbuzz_matches_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.jwt.secret=test-secret-key-that-is-at-least-thirty-two-bytes",
        "app.simulation.scheduler-enabled=false"
})
@AutoConfigureMockMvc
class MatchApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private MatchEngineService matchEngineService;

    @BeforeEach
    void clearMatchTestData() {
        ballRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void exposesDemoMatchAndReturnsDeliveriesAfterRequestedSequence() throws Exception {
        mockMvc.perform(get("/api/matches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("demo"))
                .andExpect(jsonPath("$[0].homeTeam").value("India"))
                .andExpect(jsonPath("$[0].awayTeam").value("Australia"))
                .andExpect(jsonPath("$[0].innings").value(1))
                .andExpect(jsonPath("$[0].overs").value("0.0"));

        matchEngineService.simulateNextDelivery("demo");
        matchEngineService.simulateNextDelivery("demo");

        mockMvc.perform(get("/api/matches/demo/balls").param("since", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(1))
                .andExpect(jsonPath("$.balls[0].sequence").value(2))
                .andExpect(jsonPath("$.balls[0].seq").value(2));
    }

    @Test
    void signupContractBallEnvelopeIncludesEveryBallAfterSequence() throws Exception {
        matchEngineService.simulateNextDelivery("demo");
        mockMvc.perform(get("/api/matches/demo/balls").param("since", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(1))
                .andExpect(jsonPath("$.balls[0].seq").value(1));
    }

    @Test
    void onlyAdminCanEnableMatchSimulation() throws Exception {
        mockMvc.perform(post("/api/matches/demo/simulate"))
                .andExpect(status().isUnauthorized());

        User admin = userRepository.saveAndFlush(
                new User("admin@example.com", "adminfan", "test-hash", Role.ADMIN));
        String token = jwtService.generateToken(admin.getId(), Role.ADMIN);

        mockMvc.perform(post("/api/matches/demo/simulate")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("demo"))
                .andExpect(jsonPath("$.simulationEnabled").value(true));
    }

    @Test
    void advancesToNextInningsAfterTenWicketsWithoutResettingSequence() {
        Match demo = matchRepository.findByMatchKey("demo").orElseThrow();
        for (long sequence = 1; sequence <= 10; sequence++) {
            Ball wicket = new Ball(
                    demo, sequence, 1, (int) ((sequence - 1) / 6), (int) ((sequence - 1) % 6 + 1));
            wicket.setWicket(true);
            wicket.setLegalDelivery(true);
            wicket.setCommentary("Wicket");
            ballRepository.save(wicket);
        }
        ballRepository.flush();

        var nextDelivery = matchEngineService.simulateNextDelivery("demo");

        org.junit.jupiter.api.Assertions.assertEquals(11, nextDelivery.sequence());
        org.junit.jupiter.api.Assertions.assertEquals(2, nextDelivery.innings());
        org.junit.jupiter.api.Assertions.assertEquals(0, nextDelivery.over());
        org.junit.jupiter.api.Assertions.assertEquals(1, nextDelivery.ball());
    }
}
