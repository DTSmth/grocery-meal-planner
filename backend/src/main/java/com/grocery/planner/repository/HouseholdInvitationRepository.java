package com.grocery.planner.repository;

import com.grocery.planner.model.HouseholdInvitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface HouseholdInvitationRepository extends JpaRepository<HouseholdInvitation, UUID> {
    Optional<HouseholdInvitation> findByToken(String token);
}
