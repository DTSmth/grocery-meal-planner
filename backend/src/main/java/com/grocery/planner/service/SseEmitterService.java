package com.grocery.planner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

/**
 * Manages SSE connections per household.
 * Broadcasts events to all connected clients in a household.
 *
 * One SseEmitter per browser tab. Multiple tabs in the same household
 * all receive the same events.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SseEmitterService {

    private final ObjectMapper objectMapper;

    // householdId → list of active emitters
    private final Map<UUID, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    /**
     * Registers a new SSE connection for the given household.
     * @return the emitter to write to from the SSE endpoint
     */
    public SseEmitter subscribe(UUID householdId) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);

        emitters.computeIfAbsent(householdId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> remove(householdId, emitter));
        emitter.onTimeout(() -> remove(householdId, emitter));
        emitter.onError(e -> remove(householdId, emitter));

        // Send initial keep-alive
        try {
            emitter.send(SseEmitter.event().comment("connected"));
        } catch (IOException e) {
            remove(householdId, emitter);
        }

        log.debug("SSE client connected: household={}", householdId);
        return emitter;
    }

    /**
     * Broadcasts an event to all connected clients in the household.
     * @param eventName e.g. "parse.complete", "plan.updated", "pantry.updated"
     * @param data      any object — will be serialized to JSON
     */
    public void broadcast(UUID householdId, String eventName, Object data) {
        List<SseEmitter> list = emitters.get(householdId);
        if (list == null || list.isEmpty()) return;

        String json;
        try {
            json = objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.error("Failed to serialize SSE event data", e);
            return;
        }

        List<SseEmitter> dead = new CopyOnWriteArrayList<>();
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(json));
            } catch (IOException e) {
                dead.add(emitter);
            }
        }
        list.removeAll(dead);
        log.debug("SSE broadcast: household={} event={} recipients={}", householdId, eventName, list.size());
    }

    private void remove(UUID householdId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(householdId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) emitters.remove(householdId);
        }
        log.debug("SSE client disconnected: household={}", householdId);
    }
}
