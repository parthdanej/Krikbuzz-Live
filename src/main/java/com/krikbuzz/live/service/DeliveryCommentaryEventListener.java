package com.krikbuzz.live.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class DeliveryCommentaryEventListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeliveryCommentaryEventListener.class);

    private final AsyncDeliveryCommentaryService commentaryService;

    public DeliveryCommentaryEventListener(AsyncDeliveryCommentaryService commentaryService) {
        this.commentaryService = commentaryService;
    }

    @Order(Ordered.LOWEST_PRECEDENCE)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBallStored(BallStoredEvent event) {
        try {
            commentaryService.generateAndStore(event);
        } catch (TaskRejectedException exception) {
            LOGGER.warn("AI commentary queue is full for delivery {} in match {}",
                    event.delivery().sequence(), event.matchKey());
        }
    }
}
