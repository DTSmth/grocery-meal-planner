package com.grocery.planner.service;

import com.grocery.planner.exception.GroceryAppException;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory per-user rate limiter using Bucket4j token bucket.
 * URL import: 20 requests per user per hour.
 */
@Service
@Slf4j
public class RateLimiterService {

    private final Map<UUID, Bucket> urlImportBuckets = new ConcurrentHashMap<>();

    public void checkUrlImport(UUID userId) {
        Bucket bucket = urlImportBuckets.computeIfAbsent(userId, this::newUrlImportBucket);
        if (!bucket.tryConsume(1)) {
            log.warn("rate.limit.exceeded userId={} endpoint=url-import", userId);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many recipe imports. Try again in a few minutes.");
        }
    }

    private Bucket newUrlImportBucket(UUID userId) {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(20)
                        .refillGreedy(20, Duration.ofHours(1))
                        .build())
                .build();
    }
}
