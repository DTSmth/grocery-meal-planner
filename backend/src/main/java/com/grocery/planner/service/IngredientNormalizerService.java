package com.grocery.planner.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grocery.planner.exception.ClaudeApiException;
import com.grocery.planner.exception.RecipeParseException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Normalizes raw ingredient text into canonical form using Claude.
 *
 * Normalization schema per ingredient:
 *   - canonical_name: lowercase, generic (e.g., "olive oil" not "EVOO")
 *   - quantity: decimal amount, or null
 *   - unit: standardized unit string, or null
 *   - category: produce|dairy|meat|seafood|dry_goods|frozen|condiments|beverages|bakery|spices|other
 *   - raw_text: original text
 *
 * Unit conversion (e.g., 500g → g) is handled by UnitConversionService at aggregation time.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IngredientNormalizerService {

    private final ClaudeService claude;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
        You are a cooking ingredient parser. Normalize each ingredient into structured JSON.

        For each ingredient, return:
        - canonical_name: lowercase generic ingredient name (e.g., "olive oil" not "extra virgin olive oil")
        - quantity: numeric decimal amount, or null if not specified
        - unit: ONE of: g, kg, oz, lb, ml, l, tsp, tbsp, cup, fl oz, pint, quart, gallon,
                whole, clove, slice, pinch, bunch, can, package, piece, sprig, leaf, stalk, head, or null
        - category: ONE of: produce, dairy, meat, seafood, dry_goods, frozen, condiments,
                    beverages, bakery, spices, other
        - raw_text: the original ingredient text unchanged

        Return ONLY a valid JSON array. No explanation, no markdown, no code blocks.
        Example:
        [{"canonical_name":"olive oil","quantity":2.0,"unit":"tbsp","category":"condiments","raw_text":"2 tbsp extra virgin olive oil"}]
        """;

    public List<NormalizedIngredient> normalize(List<String> rawIngredients) {
        if (rawIngredients.isEmpty()) return List.of();

        String userMessage = "Normalize these ingredients:\n" +
                String.join("\n", rawIngredients.stream().map(s -> "- " + s).toList());

        try {
            String json = claude.complete(SYSTEM_PROMPT, userMessage);
            // Strip any accidental markdown code fences
            json = json.trim();
            if (json.startsWith("```")) {
                json = json.replaceAll("```json?", "").replaceAll("```", "").trim();
            }
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (ClaudeApiException e) {
            throw e; // already retried — propagate up
        } catch (Exception e) {
            log.error("Failed to parse Claude normalization response: {}", e.getMessage());
            throw new RecipeParseException("AI returned invalid ingredient data", e);
        }
    }

    public record NormalizedIngredient(
            String canonical_name,
            BigDecimal quantity,
            String unit,
            String category,
            String raw_text
    ) {}
}
