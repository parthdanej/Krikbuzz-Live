package com.krikbuzz.live;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.ExtraType;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.RunsBucket;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.PredictionRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.service.MatchEngineService;
import com.krikbuzz.live.service.PredictionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:krikbuzz_predictions_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.******spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.jwt.secret=test-secret-key-that-is-at-least-thirty-two-bytes",
        "app.simulation.scheduler-enabled=false"
})
@AutoConfigureMockMvc
class PredictionApiTest {

    @NonNull
    private static final MediaType JSON = Objects.requireNonNull(MediaType.APPLICATION_JSON);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private PredictionRepository predictionRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private MatchEngineService matchEngineService;

    @Autowired
    private PredictionService predictionService;

    @BeforeEach
    void clearPredictionData() {
        predictionRepository.deleteAll();
        ballRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void requiresFanAuthenticationAndRejectsDuplicatePredictions() throws Exception {
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .contentType(JSON)
                        .content("{\"runsBucket\":\"0-5\"}"))
                .andExpect(status().isUnauthorized());

        User fan = createUser("predictor@example.com", "predictor", Role.FAN);
        String token = jwtService.generateToken(fan.getId(), fan.getRole());
        var request = post("/api/matches/demo/predictions")
                .header("Authorization", "Bearer " + token)
                .contentType(JSON)
                .content(Objects.requireNonNull(
                        objectMapper.writeValueAsString(java.util.Map.of("runsBucket", "0-5"))));

        mockMvc.perform(request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.innings").value(1))
                .andExpect(jsonPath("$.over").value(1))
                .andExpect(jsonPath("$.runsBucket").value("0-5"))
                .andExpect(jsonPath("$.settled").value(false));

        User admin = createUser("admin-predict@example.com", "adminpredict", Role.ADMIN);
        String adminToken = jwtService.generateToken(admin.getId(), admin.getRole());
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(JSON)
                        .content("{\"runsBucket\":\"0-5\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("{\"runsBucket\":\"6-10\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void acceptsContractPredictionFieldsAndRejectsAStaleOverTarget() throws Exception {
        User fan = createUser("contract-predict@example.com", "contractpredict", Role.FAN);
        String token = jwtService.generateToken(fan.getId(), fan.getRole());

        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("""
                                {"innings":1,"over":1,"bucket":"0-5"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.innings").value(1))
                .andExpect(jsonPath("$.over").value(1))
                .andExpect(jsonPath("$.runsBucket").value("0-5"));

        User anotherFan = createUser("stale-predict@example.com", "stalepredict", Role.FAN);
        String anotherToken = jwtService.generateToken(anotherFan.getId(), anotherFan.getRole());
        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + anotherToken)
                        .contentType(JSON)
                        .content("""
                                {"innings":1,"over":2,"bucket":"6-10"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void anOverAlreadyStartedIsLockedAndPredictionMovesToTheNextOver() throws Exception {
        User fan = createUser("lock@example.com", "lockfan", Role.FAN);
        matchEngineService.simulateNextDelivery("demo");
        String token = jwtService.generateToken(fan.getId(), fan.getRole());

        mockMvc.perform(post("/api/matches/demo/predictions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content("{\"runsBucket\":\"11+\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.innings").value(1))
                .andExpect(jsonPath("$.over").value(2));
    }

    @Test
    void scoresFromStoredDeliveriesAndRanksLeaderboardByTotalPoints() throws Exception {
        Match match = matchRepository.findByMatchKey("demo").orElseThrow();
        User correct = createUser("correct@example.com", "correctfan", Role.FAN);
        User adjacent = createUser("adjacent@example.com", "adjacentfan", Role.FAN);
        User incorrect = createUser("incorrect@example.com", "incorrectfan", Role.FAN);

        List<Ball> over = new ArrayList<>();
        for (int ballNumber = 1; ballNumber <= 5; ballNumber++) {
            Ball ball = new Ball(match, (long) ballNumber, 1, 0, ballNumber);
            ball.setRunsScored(2);
            ball.setLegalDelivery(true);
            over.add(ball);
        }
        Ball wide = new Ball(match, 6L, 1, 0, 6);
        wide.setExtras(2);
        wide.setExtraType(ExtraType.WIDE);
        wide.setLegalDelivery(false);
        over.add(wide);
        Ball sixthLegalBall = new Ball(match, 7L, 1, 0, 6);
        sixthLegalBall.setLegalDelivery(true);
        over.add(sixthLegalBall);
        ballRepository.saveAllAndFlush(over);
        predictionRepository.saveAllAndFlush(Objects.requireNonNull(List.of(
                new Prediction(correct, match, 1, 1, RunsBucket.ELEVEN_PLUS),
                new Prediction(adjacent, match, 1, 1, RunsBucket.SIX_TO_TEN),
                new Prediction(incorrect, match, 1, 1, RunsBucket.ZERO_TO_FIVE))));

        predictionService.scoreCompletedOver(match.getId(), 1, 1);

        assertEquals(10, predictionRepository.findByUserIdOrderByCreatedAtDesc(correct.getId())
                .getFirst().getPoints());
        assertEquals(3, predictionRepository.findByUserIdOrderByCreatedAtDesc(adjacent.getId())
                .getFirst().getPoints());
        assertEquals(0, predictionRepository.findByUserIdOrderByCreatedAtDesc(incorrect.getId())
                .getFirst().getPoints());

        mockMvc.perform(get("/api/matches/demo/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].username").value("correctfan"))
                .andExpect(jsonPath("$[0].points").value(10))
                .andExpect(jsonPath("$[1].rank").value(2))
                .andExpect(jsonPath("$[1].username").value("adjacentfan"))
                .andExpect(jsonPath("$[1].points").value(3))
                .andExpect(jsonPath("$[2].rank").value(3))
                .andExpect(jsonPath("$[2].username").value("incorrectfan"))
                .andExpect(jsonPath("$[2].points").value(0));
    }

    private User createUser(String email, String username, Role role) {
        return userRepository.saveAndFlush(new User(email, username, "test-password-hash", role));
    }
}
