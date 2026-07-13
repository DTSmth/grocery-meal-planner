package com.grocery.planner.repository;

import com.grocery.planner.model.PantryItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PantryItemRepository extends JpaRepository<PantryItem, UUID> {
    List<PantryItem> findByHouseholdIdOrderByCanonicalNameAsc(UUID householdId);
    Optional<PantryItem> findByHouseholdIdAndCanonicalNameIgnoreCase(UUID householdId, String canonicalName);
    boolean existsByIdAndHouseholdId(UUID id, UUID householdId);
}
