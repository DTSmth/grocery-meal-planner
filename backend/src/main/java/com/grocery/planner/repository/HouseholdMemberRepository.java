package com.grocery.planner.repository;

import com.grocery.planner.model.HouseholdMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, HouseholdMember.HouseholdMemberId> {
    List<HouseholdMember> findByIdHouseholdId(UUID householdId);
    Optional<HouseholdMember> findByIdUserId(UUID userId);
}
