package com.krikbuzz.live;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.ChatMessage;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.entity.Role;
import com.krikbuzz.live.entity.RunsBucket;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.ChatMessageRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.PredictionRepository;
import com.krikbuzz.live.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static java.util.Objects.requireNonNull;

@DataJpaTest
class PersistenceMappingTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private BallRepository ballRepository;

    @Autowired
    private PredictionRepository predictionRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Test
    void persistsDomainEntitiesAndTheirRelationships() {
        User user = userRepository.saveAndFlush(new User("fan@example.com", "cricketfan", "hashed", Role.FAN));
        Match match = matchRepository.saveAndFlush(new Match("match-1", "Home", "Away"));

        Ball ball = ballRepository.saveAndFlush(new Ball(match, 1L, 1, 0, 1));
        Prediction prediction = predictionRepository.saveAndFlush(
                new Prediction(user, match, 1, 1, RunsBucket.SIX_TO_TEN));
        ChatMessage message = chatMessageRepository.saveAndFlush(new ChatMessage(user, match, "Good shot"));

        assertEquals(match.getId(), ballRepository.findById(requireNonNull(ball.getId()))
                .orElseThrow().getMatch().getId());
        assertEquals(user.getId(),
                predictionRepository.findById(requireNonNull(prediction.getId())).orElseThrow().getUser().getId());
        assertEquals(match.getId(),
                predictionRepository.findById(requireNonNull(prediction.getId())).orElseThrow().getMatch().getId());
        assertEquals(user.getId(),
                chatMessageRepository.findById(requireNonNull(message.getId())).orElseThrow().getUser().getId());
        assertEquals(match.getId(),
                chatMessageRepository.findById(requireNonNull(message.getId())).orElseThrow().getMatch().getId());
    }

    @Test
    void enforcesUniqueMatchKeyConstraint() {
        matchRepository.saveAndFlush(new Match("match-unique", "Home", "Away"));

        assertThrows(DataIntegrityViolationException.class,
                () -> matchRepository.saveAndFlush(new Match("match-unique", "Other Home", "Other Away")));
    }

    @Test
    void predictionUniquenessIncludesInningsAndRejectsDuplicateSameInningsOver() {
        User user = userRepository.saveAndFlush(new User("prediction@example.com", "predictionfan", "hashed", Role.FAN));
        Match match = matchRepository.saveAndFlush(new Match("prediction-match", "Home", "Away"));
        predictionRepository.saveAndFlush(new Prediction(user, match, 1, 1, RunsBucket.SIX_TO_TEN));

        predictionRepository.saveAndFlush(new Prediction(user, match, 2, 1, RunsBucket.SIX_TO_TEN));

        assertThrows(DataIntegrityViolationException.class,
                () -> predictionRepository.saveAndFlush(
                        new Prediction(user, match, 1, 1, RunsBucket.ELEVEN_PLUS)));
    }
}
