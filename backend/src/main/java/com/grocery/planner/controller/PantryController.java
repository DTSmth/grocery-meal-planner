package com.grocery.planner.controller;

import com.grocery.planner.model.PantryItem;
import com.grocery.planner.security.AuthenticatedUser;
import com.grocery.planner.service.PantryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/pantry")
@RequiredArgsConstructor
public class PantryController {

    private final PantryService pantryService;

    @GetMapping
    public List<PantryResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return pantryService.list(user.getHouseholdId()).stream()
                .map(PantryResponse::from).toList();
    }

    record UpsertBody(@NotBlank String canonicalName, BigDecimal quantity, String unit) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PantryResponse upsert(@Valid @RequestBody UpsertBody body,
                                 @AuthenticationPrincipal AuthenticatedUser user) {
        return PantryResponse.from(
                pantryService.upsert(user.getHouseholdId(), body.canonicalName(),
                                     body.quantity(), body.unit()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser user) {
        pantryService.delete(id, user.getHouseholdId());
    }

    record PantryResponse(UUID id, String canonicalName, BigDecimal quantity, String unit) {
        static PantryResponse from(PantryItem p) {
            return new PantryResponse(p.getId(), p.getCanonicalName(), p.getQuantity(), p.getUnit());
        }
    }
}
