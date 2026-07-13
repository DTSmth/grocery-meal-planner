package com.grocery.planner.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;

/**
 * Converts ingredient quantities to a common unit within the same family
 * so they can be aggregated on the shopping list.
 *
 * Unit families:
 *   MASS:   g, kg, oz, lb  → standard: g
 *   VOLUME: ml, l, tsp, tbsp, cup, fl oz, pint, quart, gallon → standard: ml
 *   COUNT:  whole, clove, slice, pinch, bunch, can, package, piece → not converted
 */
@Service
public class UnitConversionService {

    public enum UnitFamily { MASS, VOLUME, COUNT, UNKNOWN }

    // Conversion factors to the standard unit (g for MASS, ml for VOLUME)
    private static final Map<String, BigDecimal> TO_GRAMS = Map.of(
            "g", BigDecimal.ONE,
            "kg", new BigDecimal("1000"),
            "oz", new BigDecimal("28.3495"),
            "lb", new BigDecimal("453.592")
    );

    private static final Map<String, BigDecimal> TO_ML = Map.ofEntries(
            Map.entry("ml", BigDecimal.ONE),
            Map.entry("l", new BigDecimal("1000")),
            Map.entry("tsp", new BigDecimal("4.92892")),
            Map.entry("tbsp", new BigDecimal("14.7868")),
            Map.entry("cup", new BigDecimal("236.588")),
            Map.entry("fl oz", new BigDecimal("29.5735")),
            Map.entry("pint", new BigDecimal("473.176")),
            Map.entry("quart", new BigDecimal("946.353")),
            Map.entry("gallon", new BigDecimal("3785.41"))
    );

    private static final java.util.Set<String> COUNT_UNITS = java.util.Set.of(
            "whole", "clove", "slice", "pinch", "bunch", "can", "package",
            "piece", "sprig", "leaf", "stalk", "head", "ear", "fillet"
    );

    public UnitFamily familyOf(String unit) {
        if (unit == null) return UnitFamily.UNKNOWN;
        String u = unit.toLowerCase().trim();
        if (TO_GRAMS.containsKey(u)) return UnitFamily.MASS;
        if (TO_ML.containsKey(u)) return UnitFamily.VOLUME;
        if (COUNT_UNITS.contains(u)) return UnitFamily.COUNT;
        return UnitFamily.UNKNOWN;
    }

    /** True if both units can be aggregated together. */
    public boolean areCompatible(String unit1, String unit2) {
        if (unit1 == null && unit2 == null) return true;
        if (unit1 == null || unit2 == null) return false;
        UnitFamily f1 = familyOf(unit1);
        UnitFamily f2 = familyOf(unit2);
        return f1 != UnitFamily.UNKNOWN && f1 == f2;
    }

    /**
     * Converts qty in fromUnit to the standard unit for the family
     * (grams for MASS, ml for VOLUME).
     * Returns empty if conversion is not possible.
     */
    public Optional<ConversionResult> toStandardUnit(BigDecimal qty, String fromUnit) {
        if (qty == null || fromUnit == null) return Optional.empty();
        String u = fromUnit.toLowerCase().trim();

        if (TO_GRAMS.containsKey(u)) {
            return Optional.of(new ConversionResult(
                    qty.multiply(TO_GRAMS.get(u)).setScale(4, RoundingMode.HALF_UP), "g"));
        }
        if (TO_ML.containsKey(u)) {
            return Optional.of(new ConversionResult(
                    qty.multiply(TO_ML.get(u)).setScale(4, RoundingMode.HALF_UP), "ml"));
        }
        return Optional.empty();
    }

    public record ConversionResult(BigDecimal quantity, String unit) {}
}
