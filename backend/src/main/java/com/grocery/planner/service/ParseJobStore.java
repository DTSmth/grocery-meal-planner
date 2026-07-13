package com.grocery.planner.service;

import com.grocery.planner.exception.RecipeParseException;
import com.grocery.planner.service.RecipeParserService.ParsedRecipe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages async recipe URL parse jobs.
 * Jobs are tracked in-memory (ConcurrentHashMap).
 *
 * NOTE: Jobs are lost on server restart. If the client receives no SSE parse.complete
 * within 30 seconds, it should show a "Retry" button.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ParseJobStore {

    private final RecipeParserService parser;
    private final SseEmitterService sse;

    // Simple status tracking (not the CompletableFuture itself, to avoid memory leaks)
    private final Map<String, String> jobStatus = new ConcurrentHashMap<>();

    /**
     * Submits a URL for async parsing.
     * @return jobId to correlate with the incoming SSE parse.complete event
     */
    public String submit(UUID householdId, String url) {
        String jobId = UUID.randomUUID().toString();
        jobStatus.put(jobId, "PENDING");
        parseAsync(householdId, url, jobId);
        return jobId;
    }

    @Async("asyncExecutor")
    protected void parseAsync(UUID householdId, String url, String jobId) {
        log.info("recipe.parse.start jobId={} url={}", jobId, url);
        try {
            ParsedRecipe result = parser.parseUrl(url);
            jobStatus.put(jobId, "DONE");

            sse.broadcast(householdId, "parse.complete", Map.of(
                    "jobId", jobId,
                    "name", result.name(),
                    "ingredients", result.ingredients()
            ));
            log.info("recipe.parse.done jobId={} ingredients={}", jobId, result.ingredients().size());
        } catch (RecipeParseException e) {
            jobStatus.put(jobId, "FAILED");
            sse.broadcast(householdId, "parse.error", Map.of(
                    "jobId", jobId,
                    "message", e.getMessage()
            ));
            log.warn("recipe.parse.failed jobId={} reason={}", jobId, e.getMessage());
        } catch (Exception e) {
            jobStatus.put(jobId, "FAILED");
            sse.broadcast(householdId, "parse.error", Map.of(
                    "jobId", jobId,
                    "message", "Unexpected error — please enter ingredients manually"
            ));
            log.error("recipe.parse.unexpected jobId={}", jobId, e);
        } finally {
            // Clean up after a delay to allow status queries
            jobStatus.remove(jobId);
        }
    }
}
