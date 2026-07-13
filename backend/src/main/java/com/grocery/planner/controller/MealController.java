package com.grocery.planner.controller;

import com.grocery.planner.model.Ingredient;
import com.grocery.planner.model.Meal;
import com.grocery.planner.security.AuthenticatedUser;
import com.grocery.planner.service.*;
import com.grocery.planner.service.IngredientNormalizerService.NormalizedIngredient;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/meals")
@RequiredArgsConstructor
public class MealController {

    private final MealService mealService;
    private final ParseJobStore parseJobStore;
    private final RateLimiterService rateLimiter;

    // --- List meals ---
    @GetMapping
    public List<MealResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return mealService.listMeals(user.getHouseholdId()).stream()
                .map(MealResponse::fromWithIngredients)
                .toList();
    }

    // --- Get single meal with ingredients ---
    @GetMapping("/{id}")
    public MealResponse get(@PathVariable UUID id,
                            @AuthenticationPrincipal AuthenticatedUser user) {
        return MealResponse.fromWithIngredients(
                mealService.getMealWithIngredients(id, user.getHouseholdId()));
    }

    // --- Create meal manually ---
    record CreateMealBody(
            @NotBlank String name,
            String sourceUrl,
            Integer defaultServings,
            List<IngredientBody> ingredients) {}

    record IngredientBody(
            @NotBlank String rawText,
            @NotBlank String canonicalName,
            BigDecimal quantity,
            String unit,
            String category) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MealResponse create(@Valid @RequestBody CreateMealBody body,
                               @AuthenticationPrincipal AuthenticatedUser user) {
        var normalized = (body.ingredients() != null ? body.ingredients() : List.<IngredientBody>of())
                .stream()
                .map(i -> new NormalizedIngredient(i.canonicalName(), i.quantity(), i.unit(),
                                                   i.category(), i.rawText()))
                .toList();

        Meal saved = mealService.createMeal(user.getHouseholdId(), body.name(), body.sourceUrl(),
                body.defaultServings() != null ? body.defaultServings() : 4, normalized);
        return MealResponse.fromWithIngredients(saved);
    }

    // --- Async URL import (returns 202 + jobId; result delivered via SSE parse.complete) ---
    record ImportUrlBody(@NotBlank String url) {}

    @PostMapping("/import-url")
    public ResponseEntity<Map<String, String>> importUrl(
            @Valid @RequestBody ImportUrlBody body,
            @AuthenticationPrincipal AuthenticatedUser user) {

        rateLimiter.checkUrlImport(user.getUserId());
        String jobId = parseJobStore.submit(user.getHouseholdId(), body.url());
        return ResponseEntity.accepted().body(Map.of("jobId", jobId));
    }

    // --- Delete meal ---
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser user) {
        mealService.deleteMeal(id, user.getHouseholdId());
    }

    // --- Response DTOs ---
    record MealResponse(UUID id, String name, String sourceUrl, int defaultServings,
                        List<IngredientResponse> ingredients) {
        static MealResponse from(Meal m) {
            return new MealResponse(m.getId(), m.getName(), m.getSourceUrl(),
                                    m.getDefaultServings(), List.of());
        }
        static MealResponse fromWithIngredients(Meal m) {
            var ings = m.getIngredients().stream().map(IngredientResponse::from).toList();
            return new MealResponse(m.getId(), m.getName(), m.getSourceUrl(),
                                    m.getDefaultServings(), ings);
        }
    }

    record IngredientResponse(UUID id, String rawText, String canonicalName,
                              BigDecimal quantity, String unit, String category) {
        static IngredientResponse from(Ingredient i) {
            return new IngredientResponse(i.getId(), i.getRawText(), i.getCanonicalName(),
                                         i.getQuantity(), i.getUnit(), i.getCategory());
        }
    }
}
