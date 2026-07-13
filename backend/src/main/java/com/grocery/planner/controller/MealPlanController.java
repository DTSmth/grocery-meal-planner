package com.grocery.planner.controller;

import com.grocery.planner.model.MealPlanEntry;
import com.grocery.planner.security.AuthenticatedUser;
import com.grocery.planner.service.MealPlanService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/plan")
@RequiredArgsConstructor
public class MealPlanController {

    private final MealPlanService mealPlanService;

    @GetMapping
    public List<PlanEntryResponse> getWeek(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return mealPlanService.getWeek(user.getHouseholdId(), start, end).stream()
                .map(PlanEntryResponse::from).toList();
    }

    record AddEntryBody(@NotNull UUID mealId, @NotNull LocalDate date, BigDecimal servingScale) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanEntryResponse addEntry(@Valid @RequestBody AddEntryBody body,
                                      @AuthenticationPrincipal AuthenticatedUser user) {
        return PlanEntryResponse.from(
                mealPlanService.addEntry(user.getHouseholdId(), body.mealId(),
                                         body.date(), body.servingScale()));
    }

    record UpdateServingsBody(@NotNull BigDecimal servingScale) {}

    @PatchMapping("/{id}/servings")
    public PlanEntryResponse updateServings(@PathVariable UUID id,
                                            @Valid @RequestBody UpdateServingsBody body,
                                            @AuthenticationPrincipal AuthenticatedUser user) {
        return PlanEntryResponse.from(
                mealPlanService.updateServings(id, user.getHouseholdId(), body.servingScale()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser user) {
        mealPlanService.removeEntry(id, user.getHouseholdId());
    }

    record PlanEntryResponse(UUID id, UUID mealId, String mealName, LocalDate plannedDate,
                              BigDecimal servingScale, int defaultServings) {
        static PlanEntryResponse from(MealPlanEntry e) {
            return new PlanEntryResponse(e.getId(), e.getMeal().getId(), e.getMeal().getName(),
                                         e.getPlannedDate(), e.getServingScale(),
                                         e.getMeal().getDefaultServings());
        }
    }
}
