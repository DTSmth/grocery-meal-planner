package com.grocery.planner.service;

import com.grocery.planner.exception.ResourceNotFoundException;
import com.grocery.planner.model.PantryItem;
import com.grocery.planner.repository.PantryItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PantryService {

    private final PantryItemRepository pantryRepo;
    private final SseEmitterService sse;

    @Transactional(readOnly = true)
    public List<PantryItem> list(UUID householdId) {
        return pantryRepo.findByHouseholdIdOrderByCanonicalNameAsc(householdId);
    }

    @Transactional
    public PantryItem upsert(UUID householdId, String canonicalName, BigDecimal quantity, String unit) {
        PantryItem item = pantryRepo
                .findByHouseholdIdAndCanonicalNameIgnoreCase(householdId, canonicalName)
                .orElse(PantryItem.builder().householdId(householdId)
                        .canonicalName(canonicalName.toLowerCase().trim()).build());

        item.setQuantity(quantity);
        item.setUnit(unit);

        PantryItem saved = pantryRepo.save(item);
        sse.broadcast(householdId, "pantry.updated", Map.of("item", saved.getCanonicalName()));
        return saved;
    }

    @Transactional
    public void delete(UUID itemId, UUID householdId) {
        if (!pantryRepo.existsByIdAndHouseholdId(itemId, householdId)) {
            throw new ResourceNotFoundException("Pantry item not found: " + itemId);
        }
        pantryRepo.deleteById(itemId);
        sse.broadcast(householdId, "pantry.updated", Map.of("deleted", itemId));
    }
}
