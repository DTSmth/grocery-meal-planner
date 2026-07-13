package com.grocery.planner.service;

import com.grocery.planner.exception.ResourceNotFoundException;
import com.grocery.planner.model.Ingredient;
import com.grocery.planner.model.Meal;
import com.grocery.planner.repository.MealRepository;
import com.grocery.planner.service.IngredientNormalizerService.NormalizedIngredient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class MealService {

    private final MealRepository mealRepo;
    private final SseEmitterService sse;

    @Transactional(readOnly = true)
    public List<Meal> listMeals(UUID householdId) {
        return mealRepo.findAllWithIngredientsByHouseholdId(householdId);
    }

    @Transactional(readOnly = true)
    public Meal getMealWithIngredients(UUID mealId, UUID householdId) {
        return mealRepo.findByIdAndHouseholdIdWithIngredients(mealId, householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Meal not found: " + mealId));
    }

    @Transactional
    public Meal createMeal(UUID householdId, String name, String sourceUrl, int defaultServings,
                           List<NormalizedIngredient> ingredients) {
        Meal meal = Meal.builder()
                .householdId(householdId)
                .name(name)
                .sourceUrl(sourceUrl)
                .defaultServings(defaultServings)
                .build();

        AtomicInteger order = new AtomicInteger(0);
        for (NormalizedIngredient ni : ingredients) {
            Ingredient ing = Ingredient.builder()
                    .meal(meal)
                    .rawText(ni.raw_text())
                    .canonicalName(ni.canonical_name())
                    .quantity(ni.quantity())
                    .unit(ni.unit())
                    .category(ni.category())
                    .sortOrder(order.getAndIncrement())
                    .build();
            meal.getIngredients().add(ing);
        }

        Meal saved = mealRepo.save(meal);
        sse.broadcast(householdId, "meal.added", java.util.Map.of("mealId", saved.getId()));
        return saved;
    }

    @Transactional
    public void deleteMeal(UUID mealId, UUID householdId) {
        if (!mealRepo.existsByIdAndHouseholdId(mealId, householdId)) {
            throw new ResourceNotFoundException("Meal not found: " + mealId);
        }
        mealRepo.deleteById(mealId);
        sse.broadcast(householdId, "meal.deleted", java.util.Map.of("mealId", mealId));
    }
}
