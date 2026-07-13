package com.grocery.planner.service;

import com.grocery.planner.repository.MealRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * "What can I make?" — ranks household meals by how many ingredients
 * are already in the pantry. One SQL query (no N+1).
 */
@Service
@RequiredArgsConstructor
public class SuggestionService {

    private final JdbcClient jdbc;

    public record Suggestion(
            UUID id,
            String name,
            int totalIngredients,
            int haveIngredients,
            int missingIngredients
    ) {}

    public List<Suggestion> rank(UUID householdId) {
        return jdbc.sql("""
            SELECT
                m.id               AS id,
                m.name             AS name,
                COUNT(i.id)        AS total_ingredients,
                COUNT(pi.id)       AS have_ingredients,
                COUNT(i.id) - COUNT(pi.id) AS missing_ingredients
            FROM meals m
            JOIN ingredients i ON i.meal_id = m.id
            LEFT JOIN pantry_items pi
                ON LOWER(pi.canonical_name) = LOWER(i.canonical_name)
               AND pi.household_id = :householdId
            WHERE m.household_id = :householdId
            GROUP BY m.id, m.name
            ORDER BY missing_ingredients ASC, total_ingredients ASC
            """)
                .param("householdId", householdId)
                .query((rs, row) -> new Suggestion(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("name"),
                        rs.getInt("total_ingredients"),
                        rs.getInt("have_ingredients"),
                        rs.getInt("missing_ingredients")))
                .list();
    }
}
