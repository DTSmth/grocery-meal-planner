package com.grocery.planner.repository;

import com.grocery.planner.model.MealPlanEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MealPlanEntryRepository extends JpaRepository<MealPlanEntry, UUID> {

    /**
     * Single JOIN FETCH query — avoids N+1 when computing the shopping list.
     * Loads entries, their meals, and all ingredients in one SQL statement.
     */
    @Query("""
        SELECT e FROM MealPlanEntry e
        JOIN FETCH e.meal m
        JOIN FETCH m.ingredients
        WHERE e.householdId = :householdId
          AND e.plannedDate BETWEEN :start AND :end
    """)
    List<MealPlanEntry> findWithMealsAndIngredients(
            @Param("householdId") UUID householdId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    @Query("""
        SELECT e FROM MealPlanEntry e
        JOIN FETCH e.meal
        WHERE e.householdId = :householdId
          AND e.plannedDate BETWEEN :start AND :end
        ORDER BY e.plannedDate ASC
    """)
    List<MealPlanEntry> findByHouseholdIdAndDateRange(
            @Param("householdId") UUID householdId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    boolean existsByIdAndHouseholdId(UUID id, UUID householdId);

    Optional<MealPlanEntry> findByIdAndHouseholdId(UUID id, UUID householdId);
}
