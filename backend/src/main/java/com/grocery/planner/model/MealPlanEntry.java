package com.grocery.planner.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "meal_plan_entries")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MealPlanEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meal_id", nullable = false)
    private Meal meal;

    @Column(name = "planned_date", nullable = false)
    private LocalDate plannedDate;

    /**
     * Number of servings to make. Ingredient quantities are scaled by:
     * actual_qty = ingredient.quantity * (serving_scale / meal.default_servings)
     */
    @Column(name = "serving_scale", nullable = false, precision = 5, scale = 2)
    private BigDecimal servingScale;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }
}
