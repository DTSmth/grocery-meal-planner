package com.grocery.planner.repository;

import com.grocery.planner.model.Meal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MealRepository extends JpaRepository<Meal, UUID> {

    List<Meal> findByHouseholdIdOrderByCreatedAtDesc(UUID householdId);

    @Query("SELECT DISTINCT m FROM Meal m LEFT JOIN FETCH m.ingredients WHERE m.householdId = :householdId ORDER BY m.createdAt DESC")
    List<Meal> findAllWithIngredientsByHouseholdId(@Param("householdId") UUID householdId);

    @Query("SELECT m FROM Meal m JOIN FETCH m.ingredients WHERE m.id = :id AND m.householdId = :householdId")
    Optional<Meal> findByIdAndHouseholdIdWithIngredients(@Param("id") UUID id,
                                                         @Param("householdId") UUID householdId);

    boolean existsByIdAndHouseholdId(UUID id, UUID householdId);
}
