package com.krikbuzz.live;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.exception.ChatModerationRejectedException;
import com.krikbuzz.live.exception.GeminiProviderUnavailableException;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.UserRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.service.GeminiApiClient;
import com.krikbuzz.live.service.GeminiModerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:krikbuzz_ask_match_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.jwt.secret=test-secret-key-that-is-at-least-thirty-two-bytes",
        "app.simulation.scheduler-enabled=false"
})
@AutoConfigureMockMvc
class AskMatchApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private GeminiApiClient geminiApiClient;

    @MockitoBean
    private GeminiModerationService moderationService;

    private String fanToken;

    @BeforeEach
    void seedMatchStatistics() {
        ballRepository.deleteAll();
        userRepository.deleteAll();
        User fan = userRepository.saveAndFlush(
                new User("ask-match@example.com", "askmatchfan", "test-password-hash", Role.FAN));
        fanToken = jwtService.generateToken(fan.getId(), fan.getRole());

        Match match = matchRepository.findByMatchKey("demo").orElseThrow();
        Ball first = new Ball(match, 1L, 1, 0, 1);
        first.setRunsScored(4);
        first.setExtras(1);
        first.setBatsman("A Batter");
        first.setBowler("B Bowler");
        ballRepository.save(first);

        Ball second = new Ball(match, 2L, 1, 0, 2);
        second.setWicket(true);
        second.setBatsman("B Batter");
        second.setBowler("B Bowler");
        ballRepository.save(second);

        Ball third = new Ball(match, 3L, 1, 0, 3);
        third.setRunsScored(2);
        third.setLegalDelivery(false);
        third.setBatsman("A Batter");
        third.setBowler("B Bowler");
        ballRepository.saveAndFlush(third);
    }

    @Test
    void answersWithDatabaseTotalsAndIgnoresModelGeneratedStatistics() throws Exception {
        when(geminiApiClient.generateStructured(anyString(), anyString(), anyMap(), anyInt()))
                .thenReturn(objectMapper.readTree(
                        "{\"metric\":\"TOTAL_RUNS\",\"answer\":\"The match has 999 runs.\"}"));

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType("application/json")
                        .content("{\"question\":\"How many total runs?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metric").value("TOTAL_RUNS"))
                .andExpect(jsonPath("$.answer").value("The stored deliveries record 7 total runs."));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(geminiApiClient).generateStructured(anyString(), prompt.capture(), anyMap(), anyInt());
        assertTrue(prompt.getValue().contains("How many total runs?"));
        assertFalse(prompt.getValue().contains("999"));
        assertFalse(prompt.getValue().contains("totalRuns"));
    }

    @Test
    void answersTopScorerFromStoredBatterRuns() throws Exception {
        when(geminiApiClient.generateStructured(anyString(), anyString(), anyMap(), anyInt()))
                .thenReturn(objectMapper.readTree("{\"metric\":\"TOP_SCORER\"}"));

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType("application/json")
                        .content("{\"question\":\"Who is the top scorer?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("A Batter is the top scorer with 6 runs."));
    }

    @Test
    void answersWicketsAndOversFromStoredDeliveries() throws Exception {
        doReturn(objectMapper.readTree("{\"metric\":\"TOTAL_WICKETS\"}"))
                .when(geminiApiClient).generateStructured(anyString(), anyString(), anyMap(), anyInt());
        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType("application/json")
                        .content("{\"question\":\"How many wickets have fallen?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("The stored deliveries record 1 wicket."));

        doReturn(objectMapper.readTree("{\"metric\":\"OVERS\"}"))
                .when(geminiApiClient).generateStructured(anyString(), anyString(), anyMap(), anyInt());
        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType("application/json")
                        .content("{\"question\":\"How many overs have been bowled?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("The stored deliveries total 0.2 overs (2 legal balls)."));
    }

    @Test
    void refusesQuestionsOutsideStoredStatistics() throws Exception {
        when(geminiApiClient.generateStructured(anyString(), anyString(), anyMap(), anyInt()))
                .thenReturn(objectMapper.readTree("{\"metric\":\"UNANSWERABLE\"}"));

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType("application/json")
                        .content("{\"question\":\"What is the weather at the ground?\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void refusesPerOverStatisticsThatAreNotSupported() throws Exception {
        when(geminiApiClient.generateStructured(anyString(), anyString(), anyMap(), anyInt()))
                .thenReturn(objectMapper.readTree("{\"metric\":\"TOTAL_RUNS\"}"));

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType("application/json")
                        .content("{\"question\":\"How many runs were scored in over 1?\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void rejectsModerationFailuresWithUnprocessableEntity() throws Exception {
        doThrow(new ChatModerationRejectedException())
                .when(moderationService).ensureAllowed("blocked question");

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType("application/json")
                        .content("{\"question\":\"blocked question\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void reportsGeminiProviderFailuresWithoutReturningGeneratedStatistics() throws Exception {
        doThrow(new GeminiProviderUnavailableException())
                .when(geminiApiClient).generateStructured(anyString(), anyString(), anyMap(), anyInt());

        mockMvc.perform(post("/api/matches/demo/ask")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType("application/json")
                        .content("{\"question\":\"How many total runs?\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Gemini is temporarily unavailable"));
    }
}
