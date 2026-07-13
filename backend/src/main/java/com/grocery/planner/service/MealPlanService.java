package com.grocery.planner.service;

import com.grocery.planner.exception.ResourceNotFoundException;
import com.grocery.planner.model.Meal;
import com.grocery.planner.model.MealPlanEntry;
import com.grocery.planner.repository.MealPlanEntryRepository;
import com.grocery.planner.repository.MealRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MealPlanService {

    private final MealPlanEntryRepository entryRepo;
    private final MealRepository mealRepo;
    private final SseEmitterService sse;

    @Transactional(readOnly = true)
    public List<MealPlanEntry> getWeek(UUID householdId, LocalDate start, LocalDate end) {
        return entryRepo.findByHouseholdIdAndDateRange(householdId, start, end);
    }

    @Transactional
    public MealPlanEntry addEntry(UUID householdId, UUID mealId, LocalDate date, BigDecimal servingScale) {
        Meal meal = mealRepo.findById(mealId)
                .filter(m -> m.getHouseholdId().equals(householdId))
                .orElseThrow(() -> new ResourceNotFoundException("Meal not found: " + mealId));

        BigDecimal scale = servingScale != null ? servingScale
                : BigDecimal.valueOf(meal.getDefaultServings());

        if (scale.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Serving scale must be greater than 0");
        }

        MealPlanEntry entry = entryRepo.save(MealPlanEntry.builder()
                .householdId(householdId)
                .meal(meal)
                .plannedDate(date)
                .servingScale(scale)
                .build());

        sse.broadcast(householdId, "plan.updated", Map.of("entryId", entry.getId(), "date", date));
        return entry;
    }

    @Transactional
    public MealPlanEntry updateServings(UUID entryId, UUID householdId, BigDecimal servingScale) {
        if (servingScale.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Serving scale must be greater than 0");
        }
        MealPlanEntry entry = entryRepo.findByIdAndHouseholdId(entryId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan entry not found: " + entryId));
        entry.setServingScale(servingScale);
        MealPlanEntry saved = entryRepo.save(entry);
        sse.broadcast(householdId, "plan.updated", Map.of("entryId", entryId));
        return saved;
    }

    @Transactional
    public void removeEntry(UUID entryId, UUID householdId) {
        if (!entryRepo.existsByIdAndHouseholdId(entryId, householdId)) {
            throw new ResourceNotFoundException("Plan entry not found: " + entryId);
        }
        entryRepo.deleteById(entryId);
        sse.broadcast(householdId, "plan.updated", Map.of("deleted", entryId));
    }
}
