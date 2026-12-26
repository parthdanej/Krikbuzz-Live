package com.krikbuzz.live.service;

import com.krikbuzz.live.exception.GeminiContentBlockedException;
import com.krikbuzz.live.exception.GeminiProviderUnavailableException;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class AsyncDeliveryCommentaryService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AsyncDeliveryCommentaryService.class);

    private final GeminiCommentaryService commentaryService;
    private final BallCommentaryPersistenceService persistenceService;

    public AsyncDeliveryCommentaryService(
            GeminiCommentaryService commentaryService,
            BallCommentaryPersistenceService persistenceService) {
        this.commentaryService = commentaryService;
        this.persistenceService = persistenceService;
    }

    @Async("aiTaskExecutor")
    public CompletableFuture<Void> generateAndStore(BallStoredEvent event) {
        try {
            String commentary = commentaryService.generate(event.delivery());
            persistenceService.store(event, commentary);
        } catch (GeminiProviderUnavailableException | GeminiContentBlockedException exception) {
            LOGGER.warn("AI commentary unavailable for delivery {} in match {}",
                    event.delivery().sequence(), event.matchKey());
        } catch (DataAccessException | ResourceNotFoundException exception) {
            LOGGER.error("Unable to store AI commentary for delivery {} in match {}",
                    event.delivery().sequence(), event.matchKey(), exception);
        }
        return CompletableFuture.completedFuture(null);
    }
}
