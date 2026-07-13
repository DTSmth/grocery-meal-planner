package com.grocery.planner.service;

import com.grocery.planner.model.PantryItem;
import com.grocery.planner.service.IngredientAggregatorService.AggregatedItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Pure function: subtracts pantry items from an aggregated ingredient list.
 *
 * Rules:
 *   pantry.quantity == null (has some) → item fully covered
 *   pantry.quantity >= needed → item fully covered (shown struck-through)
 *   pantry.quantity < needed → show remainder
 *   no pantry entry → item needed
 *
 * Covered items remain in the result with covered=true for display purposes.
 */
@Service
@RequiredArgsConstructor
public class PantrySubtractionService {

    private final UnitConversionService unitConv;

    public record ShoppingItem(
            String canonicalName,
            BigDecimal quantity,       // null = "as needed"
            String unit,
            String category,
            boolean covered,           // true = struck-through (pantry has it)
            boolean partial,           // true = pantry partially covers
            boolean flagged,
            String flagReason
    ) {}

    public List<ShoppingItem> subtract(List<AggregatedItem> aggregated, List<PantryItem> pantry) {
        Map<String, PantryItem> pantryByName = pantry.stream()
                .collect(Collectors.toMap(
                        p -> p.getCanonicalName().toLowerCase().trim(),
                        p -> p,
                        (a, b) -> a));

        List<ShoppingItem> result = new ArrayList<>();

        for (AggregatedItem item : aggregated) {
            String key = item.canonicalName().toLowerCase().trim();
            PantryItem p = pantryByName.get(key);

            if (p == null) {
                // Not in pantry — needed
                result.add(toShoppingItem(item, false, false));
                continue;
            }

            if (p.getQuantity() == null) {
                // "I have some" → fully covered
                result.add(toShoppingItem(item, true, false));
                continue;
            }

            if (item.quantity() == null) {
                // Item is "as needed" but pantry has it → covered
                result.add(toShoppingItem(item, true, false));
                continue;
            }

            // Try to compare quantities with unit conversion
            BigDecimal pantryQty = toCommonUnit(p.getQuantity(), p.getUnit());
            BigDecimal neededQty = toCommonUnit(item.quantity(), item.unit());

            if (pantryQty == null || neededQty == null
                    || !unitConv.areCompatible(p.getUnit(), item.unit())) {
                // Can't compare units — assume covered (conservative, avoids double-buying)
                result.add(toShoppingItem(item, true, false));
                continue;
            }

            if (pantryQty.compareTo(neededQty) >= 0) {
                // Fully covered
                result.add(toShoppingItem(item, true, false));
            } else {
                // Partial — need the difference
                BigDecimal remainder = neededQty.subtract(pantryQty).setScale(4, RoundingMode.HALF_UP);
                result.add(new ShoppingItem(item.canonicalName(), remainder, item.unit(),
                                            item.category(), false, true,
                                            item.flagged(), item.flagReason()));
            }
        }

        return result;
    }

    private BigDecimal toCommonUnit(BigDecimal qty, String unit) {
        if (qty == null || unit == null) return qty;
        return unitConv.toStandardUnit(qty, unit)
                .map(UnitConversionService.ConversionResult::quantity)
                .orElse(qty);
    }

    private ShoppingItem toShoppingItem(AggregatedItem item, boolean covered, boolean partial) {
        return new ShoppingItem(item.canonicalName(), item.quantity(), item.unit(),
                                item.category(), covered, partial,
                                item.flagged(), item.flagReason());
    }
}
