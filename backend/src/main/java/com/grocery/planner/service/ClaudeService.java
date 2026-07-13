package com.grocery.planner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grocery.planner.exception.ClaudeApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Calls the Anthropic Claude API via direct HTTP (no SDK dependency).
 * Uses Spring Retry to retry on transient failures.
 */
@Service
@Slf4j
public class ClaudeService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${anthropic.api.model}")
    private String model;

    public ClaudeService(@Value("${anthropic.api.key}") String apiKey,
                         @Value("${anthropic.api.base-url}") String baseUrl,
                         @Value("${anthropic.api.version}") String apiVersion,
                         ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("x-api-key", apiKey)
                .defaultHeader("anthropic-version", apiVersion)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    @Retryable(retryFor = ClaudeApiException.class, maxAttempts = 2,
               backoff = @Backoff(delay = 1000, multiplier = 2))
    public String complete(String systemPrompt, String userMessage) {
        var requestBody = Map.of(
                "model", model,
                "max_tokens", 4096,
                "system", systemPrompt,
                "messages", List.of(Map.of("role", "user", "content", userMessage))
        );

        try {
            String responseBody = restClient.post()
                    .uri("/v1/messages")
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            return root.path("content").get(0).path("text").asText();
        } catch (Exception e) {
            log.warn("Claude API call failed: {}", e.getMessage());
            throw new ClaudeApiException("Claude API call failed: " + e.getMessage(), e);
        }
    }

    @Recover
    public String recover(ClaudeApiException e, String systemPrompt, String userMessage) {
        log.error("Claude API failed after retries: {}", e.getMessage());
        throw new ClaudeApiException("Claude API unavailable after retries", e);
    }
}
