package com.grocery.planner.controller;

import com.grocery.planner.security.AuthenticatedUser;
import com.grocery.planner.service.SseEmitterService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/sse")
@RequiredArgsConstructor
public class SseController {

    private final SseEmitterService sseEmitterService;

    /**
     * Opens an SSE stream for the authenticated user's household.
     * Token can be passed as Bearer header OR as ?token= query param (needed for EventSource).
     *
     * Events emitted:
     *   parse.complete  — recipe URL parsing finished
     *   parse.error     — recipe URL parsing failed
     *   meal.added      — new meal created in household
     *   meal.deleted    — meal deleted
     *   plan.updated    — calendar entry added/changed/removed
     *   pantry.updated  — pantry item added/changed/removed
     */
    @GetMapping(produces = "text/event-stream")
    public SseEmitter subscribe(@AuthenticationPrincipal AuthenticatedUser user) {
        return sseEmitterService.subscribe(user.getHouseholdId());
    }
}
