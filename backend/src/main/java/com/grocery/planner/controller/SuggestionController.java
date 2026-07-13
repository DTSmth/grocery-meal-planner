package com.grocery.planner.controller;

import com.grocery.planner.security.AuthenticatedUser;
import com.grocery.planner.service.SuggestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/suggestions")
@RequiredArgsConstructor
public class SuggestionController {

    private final SuggestionService suggestionService;

    @GetMapping
    public List<SuggestionService.Suggestion> get(@AuthenticationPrincipal AuthenticatedUser user) {
        return suggestionService.rank(user.getHouseholdId());
    }
}
