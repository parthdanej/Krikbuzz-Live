package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.AskMatchResponse;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import com.krikbuzz.live.exception.UnanswerableQuestionException;
import com.krikbuzz.live.repository.MatchRepository;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AskMatchService {

    private static final Pattern SPECIFIC_SCOPE =
            Pattern.compile("\\b(?:over|innings)\\s+(?:\\d+|first|second|last|current)\\b");
    private static final Pattern RUNS_QUESTION = Pattern.compile("\\b(?:runs?|score|scoring)\\b");
    private static final Pattern WICKETS_QUESTION = Pattern.compile("\\bwickets?\\b");
    private static final Pattern OVERS_QUESTION = Pattern.compile("\\b(?:overs?|balls?)\\b");
    private static final Pattern TOP_SCORER_QUESTION = Pattern.compile(
            "\\b(?:top|highest|leading)\\s+scorers?\\b|\\bmost\\s+runs\\b|\\bwho\\s+scored\\s+(?:the\\s+)?most\\b");

    private final MatchRepository matchRepository;
    private final GeminiModerationService moderationService;
    private final GeminiQuestionClassifier questionClassifier;
    private final MatchStatisticsService statisticsService;

    public AskMatchService(
            MatchRepository matchRepository,
            GeminiModerationService moderationService,
            GeminiQuestionClassifier questionClassifier,
            MatchStatisticsService statisticsService) {
        this.matchRepository = matchRepository;
        this.moderationService = moderationService;
        this.questionClassifier = questionClassifier;
        this.statisticsService = statisticsService;
    }

    public AskMatchResponse ask(String matchIdentifier, String question) {
        moderationService.ensureAllowed(question);
        Match match = matchRepository.findByMatchKey(matchIdentifier)
                .or(() -> parseUuid(matchIdentifier).flatMap(matchRepository::findById))
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchIdentifier));
        MatchStatistics statistics = statisticsService.forMatch(match.getId());
        AskMatchMetric metric = questionClassifier.classify(question, statistics.topScorer().isPresent());

        if (metric == AskMatchMetric.UNANSWERABLE || hasUnsupportedScope(question)
                || !matchesMetric(question, metric)) {
            throw new UnanswerableQuestionException();
        }
        return new AskMatchResponse(metric.name(), answer(metric, statistics));
    }

    private String answer(AskMatchMetric metric, MatchStatistics statistics) {
        return switch (metric) {
            case TOTAL_RUNS -> "The stored deliveries record " + statistics.totalRuns()
                    + (statistics.totalRuns() == 1 ? " total run." : " total runs.");
            case TOTAL_WICKETS -> "The stored deliveries record " + statistics.wickets()
                    + (statistics.wickets() == 1 ? " wicket." : " wickets.");
            case OVERS -> "The stored deliveries total " + statistics.overs()
                    + " overs (" + statistics.legalBalls() + " legal balls).";
            case TOP_SCORER -> {
                MatchStatistics.TopScorer topScorer = statistics.topScorer().orElseThrow(
                        UnanswerableQuestionException::new);
                yield topScorer.batsman() + " is the top scorer with " + topScorer.runs()
                        + (topScorer.runs() == 1 ? " run." : " runs.");
            }
            case UNANSWERABLE -> throw new UnanswerableQuestionException();
        };
    }

    private boolean matchesMetric(String question, AskMatchMetric metric) {
        String normalized = question.toLowerCase(Locale.ROOT);
        return switch (metric) {
            case TOTAL_RUNS -> RUNS_QUESTION.matcher(normalized).find();
            case TOTAL_WICKETS -> WICKETS_QUESTION.matcher(normalized).find();
            case OVERS -> OVERS_QUESTION.matcher(normalized).find()
                    && !normalized.contains("remaining")
                    && !normalized.contains("left");
            case TOP_SCORER -> TOP_SCORER_QUESTION.matcher(normalized).find();
            case UNANSWERABLE -> false;
        };
    }

    private boolean hasUnsupportedScope(String question) {
        return SPECIFIC_SCOPE.matcher(question.toLowerCase(Locale.ROOT)).find();
    }

    private Optional<UUID> parseUuid(String value) {
        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
