package com.grocery.planner.service;

import com.grocery.planner.repository.MealPlanEntryRepository;
import com.grocery.planner.repository.PantryItemRepository;
import com.grocery.planner.service.PantrySubtractionService.ShoppingItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates the shopping list computation pipeline:
 *   MealPlanEntries → aggregate → subtract pantry → ShoppingList
 *
 * This is a pure function of (householdId, dateRange).
 * The result is never stored — always computed on demand.
 *
 * // @Cacheable(value = "shoppingList", key = "#householdId + #start + #end")
 * // Uncomment above in Phase 2 when caching is needed.
 */
@Service
@RequiredArgsConstructor
public class ShoppingListService {

    private final MealPlanEntryRepository planEntryRepo;
    private final PantryItemRepository pantryRepo;
    private final IngredientAggregatorService aggregator;
    private final PantrySubtractionService subtractor;

    @Transactional(readOnly = true)
    public List<ShoppingItem> compute(UUID householdId, LocalDate start, LocalDate end) {
        var entries = planEntryRepo.findWithMealsAndIngredients(householdId, start, end);
        if (entries.isEmpty()) return List.of();

        var aggregated = aggregator.aggregate(entries);
        var pantry = pantryRepo.findByHouseholdIdOrderByCanonicalNameAsc(householdId);
        return subtractor.subtract(aggregated, pantry);
    }
}
