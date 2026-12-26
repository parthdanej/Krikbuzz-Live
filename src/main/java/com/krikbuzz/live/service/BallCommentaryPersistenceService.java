package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import com.krikbuzz.live.repository.BallRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class BallCommentaryPersistenceService {

    private final BallRepository ballRepository;
    private final ApplicationEventPublisher eventPublisher;

    public BallCommentaryPersistenceService(
            BallRepository ballRepository, ApplicationEventPublisher eventPublisher) {
        this.ballRepository = ballRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void store(BallStoredEvent event, String commentary) {
        var deliveryId = Objects.requireNonNull(event.deliveryId());
        Ball ball = ballRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Delivery not found: " + deliveryId));
        ball.setCommentary(commentary);
        ballRepository.save(ball);
        eventPublisher.publishEvent(new BallCommentaryStoredEvent(
                event.matchKey(), event.delivery().sequence(), commentary));
    }
}
