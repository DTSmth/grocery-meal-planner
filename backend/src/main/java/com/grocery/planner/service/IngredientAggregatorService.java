package com.grocery.planner.service;

import com.grocery.planner.model.Ingredient;
import com.grocery.planner.model.MealPlanEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure function: aggregates ingredients from multiple meal plan entries into a
 * flat list, merging duplicates and scaling by serving size.
 *
 * Aggregation logic:
 *   actual_qty = ingredient.quantity * (serving_scale / meal.default_servings)
 *
 * Merging:
 *   Same canonical_name + compatible units → sum quantities (converting to standard unit)
 *   Same canonical_name + incommensurable units → kept as separate flagged entries
 *   No quantity → listed as "as needed"
 */
@Service
@RequiredArgsConstructor
public class IngredientAggregatorService {

    private final UnitConversionService unitConv;

    public record AggregatedItem(
            String canonicalName,
            BigDecimal quantity,   // null = "as needed"
            String unit,
            String category,
            boolean flagged,       // true = incommensurable units merged
            String flagReason
    ) {}

    /**
     * Aggregates ingredients from the given meal plan entries.
     * @param entries must be loaded with meal + ingredients (JOIN FETCH)
     */
    public List<AggregatedItem> aggregate(List<MealPlanEntry> entries) {
        // Map: canonical_name_lower → aggregation state
        Map<String, AggState> byName = new LinkedHashMap<>();

        for (MealPlanEntry entry : entries) {
            var meal = entry.getMeal();
            BigDecimal scale = entry.getServingScale()
                    .divide(BigDecimal.valueOf(meal.getDefaultServings()), 6, RoundingMode.HALF_UP);

            for (Ingredient ing : meal.getIngredients()) {
                String key = ing.getCanonicalName().toLowerCase().trim();
                BigDecimal scaledQty = ing.getQuantity() != null
                        ? ing.getQuantity().multiply(scale).setScale(4, RoundingMode.HALF_UP)
                        : null;

                byName.merge(key, new AggState(ing.getCanonicalName(), scaledQty, ing.getUnit(),
                                               ing.getCategory(), false, null),
                             (existing, incoming) -> merge(existing, incoming));
            }
        }

        return byName.values().stream()
                .map(s -> new AggregatedItem(s.canonicalName, s.quantity, s.unit,
                                             s.category, s.flagged, s.flagReason))
                .toList();
    }

    private AggState merge(AggState existing, AggState incoming) {
        // Both have no quantity → keep "as needed"
        if (existing.quantity == null && incoming.quantity == null) return existing;

        // One has quantity, other doesn't → can't merge cleanly; keep existing + flag
        if (existing.quantity == null || incoming.quantity == null) {
            return existing.withFlag("Mixed quantity/no-quantity entries");
        }

        // Try unit conversion
        if (unitConv.areCompatible(existing.unit, incoming.unit)) {
            var ex = unitConv.toStandardUnit(existing.quantity, existing.unit);
            var in = unitConv.toStandardUnit(incoming.quantity, incoming.unit);

            if (ex.isPresent() && in.isPresent()) {
                BigDecimal total = ex.get().quantity().add(in.get().quantity());
                return new AggState(existing.canonicalName, total, ex.get().unit(),
                                    existing.category, false, null);
            }

            // Same unit, no conversion needed (e.g., both "whole")
            if (existing.unit != null && existing.unit.equalsIgnoreCase(incoming.unit)) {
                return new AggState(existing.canonicalName,
                                    existing.quantity.add(incoming.quantity),
                                    existing.unit, existing.category, false, null);
            }
        }

        // Incommensurable — flag it
        return existing.withFlag(
                "Can't combine '" + existing.unit + "' and '" + incoming.unit + "'");
    }

    private record AggState(String canonicalName, BigDecimal quantity, String unit,
                             String category, boolean flagged, String flagReason) {
        AggState withFlag(String reason) {
            return new AggState(canonicalName, quantity, unit, category, true, reason);
        }
    }
}
