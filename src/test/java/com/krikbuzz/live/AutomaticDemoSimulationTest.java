package com.krikbuzz.live;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.service.GeminiApiClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:krikbuzz_auto_simulation_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
                "app.jwt.secret=test-secret-key-that-is-at-least-thirty-two-bytes",
                "app.simulation.scheduler-enabled=true",
                "app.simulation.interval-ms=100"
        })
class AutomaticDemoSimulationTest {

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private GeminiApiClient geminiApiClient;

    @Test
    @Timeout(value = 12, unit = TimeUnit.SECONDS)
    void newlyInitializedDemoMatchAutomaticallyProducesOrderedDeliveries() throws Exception {
        doReturn(objectMapper.readTree("{\"commentary\":\"Delivery recorded.\"}"))
                .when(geminiApiClient).generateStructured(anyString(), anyString(), anyMap(), anyInt());

        var demo = matchRepository.findByMatchKey("demo").orElseThrow();
        assertTrue(demo.isSimulationEnabled());

        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        List<Ball> deliveries = List.of();
        while (deliveries.size() < 2 && System.nanoTime() < deadline) {
            Thread.sleep(25);
            deliveries = ballRepository.findByMatchIdOrderBySequenceNumberAsc(demo.getId());
        }

        assertTrue(deliveries.size() >= 2, "The scheduler should produce deliveries automatically");
        assertEquals(1, deliveries.get(0).getSequenceNumber());
        assertEquals(2, deliveries.get(1).getSequenceNumber());
    }
}
