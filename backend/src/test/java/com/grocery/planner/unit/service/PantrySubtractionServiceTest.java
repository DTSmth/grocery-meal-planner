package com.grocery.planner.unit.service;

import com.grocery.planner.model.PantryItem;
import com.grocery.planner.service.IngredientAggregatorService.AggregatedItem;
import com.grocery.planner.service.PantrySubtractionService;
import com.grocery.planner.service.PantrySubtractionService.ShoppingItem;
import com.grocery.planner.service.UnitConversionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PantrySubtractionServiceTest {

    private PantrySubtractionService service;

    @BeforeEach
    void setUp() {
        service = new PantrySubtractionService(new UnitConversionService());
    }

    @Test
    void pantryFullyCovers_itemMarkedCovered() {
        var items = List.of(aggItem("olive oil", "6", "ml"));
        var pantry = List.of(pantryItem("olive oil", "10", "ml"));

        var result = service.subtract(items, pantry);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).covered()).isTrue();
        assertThat(result.get(0).partial()).isFalse();
    }

    @Test
    void pantryPartiallyCovers_showsRemainder() {
        var items = List.of(aggItem("flour", "300", "g"));
        var pantry = List.of(pantryItem("flour", "100", "g"));

        var result = service.subtract(items, pantry);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).covered()).isFalse();
        assertThat(result.get(0).partial()).isTrue();
        assertThat(result.get(0).quantity()).isEqualByComparingTo("200.0000");
    }

    @Test
    void pantryNullQuantity_fullyCovers() {
        var items = List.of(aggItem("olive oil", "2", "tbsp"));
        var pantry = List.of(pantryItemNoQty("olive oil")); // "I have some"

        var result = service.subtract(items, pantry);

        assertThat(result.get(0).covered()).isTrue();
    }

    @Test
    void notInPantry_itemNeeded() {
        var items = List.of(aggItem("garlic", "3", "clove"));
        var result = service.subtract(items, List.of());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).covered()).isFalse();
        assertThat(result.get(0).partial()).isFalse();
    }

    @Test
    void multipleItems_correctSplit() {
        var items = List.of(
                aggItem("olive oil", "4", "ml"),
                aggItem("pasta", "400", "g"),
                aggItem("garlic", "3", "clove")
        );
        var pantry = List.of(
                pantryItem("olive oil", "10", "ml"),  // fully covered
                pantryItem("pasta", "200", "g")        // partially covered
                // garlic: not in pantry
        );

        var result = service.subtract(items, pantry);

        assertThat(result).hasSize(3);
        var oilItem = result.stream().filter(i -> i.canonicalName().equals("olive oil")).findFirst().orElseThrow();
        var pastaItem = result.stream().filter(i -> i.canonicalName().equals("pasta")).findFirst().orElseThrow();
        var garlicItem = result.stream().filter(i -> i.canonicalName().equals("garlic")).findFirst().orElseThrow();

        assertThat(oilItem.covered()).isTrue();
        assertThat(pastaItem.partial()).isTrue();
        assertThat(pastaItem.quantity()).isEqualByComparingTo("200.0000");
        assertThat(garlicItem.covered()).isFalse();
    }

    // --- Helpers ---

    private AggregatedItem aggItem(String name, String qty, String unit) {
        return new AggregatedItem(name, new BigDecimal(qty), unit, "other", false, null);
    }

    private PantryItem pantryItem(String name, String qty, String unit) {
        PantryItem p = new PantryItem();
        p.setId(UUID.randomUUID());
        p.setCanonicalName(name);
        p.setQuantity(new BigDecimal(qty));
        p.setUnit(unit);
        return p;
    }

    private PantryItem pantryItemNoQty(String name) {
        PantryItem p = new PantryItem();
        p.setId(UUID.randomUUID());
        p.setCanonicalName(name);
        p.setQuantity(null);
        return p;
    }
}
