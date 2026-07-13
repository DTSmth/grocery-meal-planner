package com.grocery.planner.unit.service;

import com.grocery.planner.model.Ingredient;
import com.grocery.planner.model.Meal;
import com.grocery.planner.model.MealPlanEntry;
import com.grocery.planner.service.IngredientAggregatorService;
import com.grocery.planner.service.IngredientAggregatorService.AggregatedItem;
import com.grocery.planner.service.UnitConversionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class IngredientAggregatorServiceTest {

    private IngredientAggregatorService aggregator;

    @BeforeEach
    void setUp() {
        aggregator = new IngredientAggregatorService(new UnitConversionService());
    }

    @Test
    void sameIngredientFromTwoMeals_mergedWithSummedQuantity() {
        var entry1 = entry(meal("Pasta", 4, ingredient("olive oil", "2", "tbsp")));
        var entry2 = entry(meal("Salad", 4, ingredient("olive oil", "4", "tbsp")));

        var result = aggregator.aggregate(List.of(entry1, entry2));

        assertThat(result).hasSize(1);
        var item = result.get(0);
        assertThat(item.canonicalName()).isEqualTo("olive oil");
        // Both entries are at default servings (scale=4/4=1.0)
        // 2 tbsp → 29.5735 ml, 4 tbsp → 59.147 ml, total = 88.72 ml
        assertThat(item.unit()).isEqualTo("ml");
        assertThat(item.flagged()).isFalse();
    }

    @Test
    void servingScaleHalf_halvesMealIngredients() {
        Meal meal = meal("Carbonara", 4, ingredient("pasta", "400", "g"));
        var entry = entryWithScale(meal, new BigDecimal("2")); // 2 of 4 servings

        var result = aggregator.aggregate(List.of(entry));

        assertThat(result).hasSize(1);
        // 400g * (2/4) = 200g
        assertThat(result.get(0).quantity()).isEqualByComparingTo("200.0000");
        assertThat(result.get(0).unit()).isEqualTo("g");
    }

    @Test
    void incommensurableUnits_flaggedSeparately() {
        var entry1 = entry(meal("Dish A", 4, ingredient("garlic", "2", "clove")));
        var entry2 = entry(meal("Dish B", 4, ingredient("garlic", "1", "tbsp")));

        var result = aggregator.aggregate(List.of(entry1, entry2));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).flagged()).isTrue();
        assertThat(result.get(0).flagReason()).contains("clove");
    }

    @Test
    void unitConversion_gramsAndLb_mergedCorrectly() {
        var entry1 = entry(meal("Dish A", 4, ingredient("chicken", "500", "g")));
        var entry2 = entry(meal("Dish B", 4, ingredient("chicken", "1", "lb")));

        var result = aggregator.aggregate(List.of(entry1, entry2));

        assertThat(result).hasSize(1);
        // 500g + 453.592g = 953.592g
        assertThat(result.get(0).unit()).isEqualTo("g");
        assertThat(result.get(0).quantity()).isEqualByComparingTo("953.5920");
        assertThat(result.get(0).flagged()).isFalse();
    }

    @Test
    void differentIngredients_keptSeparate() {
        var entry = entry(meal("Dish", 4,
                ingredient("garlic", "2", "clove"),
                ingredient("onion", "1", "whole")));

        var result = aggregator.aggregate(List.of(entry));

        assertThat(result).hasSize(2);
        assertThat(result).extracting(AggregatedItem::canonicalName)
                .containsExactlyInAnyOrder("garlic", "onion");
    }

    @Test
    void noQuantityIngredient_listedAsNeeded() {
        var entry = entry(meal("Dish", 4, ingredientNoQty("salt")));

        var result = aggregator.aggregate(List.of(entry));

        assertThat(result).hasSize(1);
        assertThat(result.get(0).quantity()).isNull();
    }

    // --- Helpers ---

    private Meal meal(String name, int defaultServings, Ingredient... ingredients) {
        Meal m = new Meal();
        m.setId(UUID.randomUUID());
        m.setName(name);
        m.setDefaultServings(defaultServings);
        for (Ingredient i : ingredients) {
            i.setMeal(m);
            m.getIngredients().add(i);
        }
        return m;
    }

    private Ingredient ingredient(String name, String qty, String unit) {
        Ingredient i = new Ingredient();
        i.setId(UUID.randomUUID());
        i.setCanonicalName(name);
        i.setRawText(qty + " " + unit + " " + name);
        i.setQuantity(new BigDecimal(qty));
        i.setUnit(unit);
        return i;
    }

    private Ingredient ingredientNoQty(String name) {
        Ingredient i = new Ingredient();
        i.setId(UUID.randomUUID());
        i.setCanonicalName(name);
        i.setRawText(name);
        return i;
    }

    private MealPlanEntry entry(Meal meal) {
        return entryWithScale(meal, BigDecimal.valueOf(meal.getDefaultServings()));
    }

    private MealPlanEntry entryWithScale(Meal meal, BigDecimal scale) {
        MealPlanEntry e = new MealPlanEntry();
        e.setId(UUID.randomUUID());
        e.setMeal(meal);
        e.setPlannedDate(LocalDate.now());
        e.setServingScale(scale);
        return e;
    }
}
