package com.grocery.planner.repository;

import com.grocery.planner.model.Household;
import com.grocery.planner.model.HouseholdMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdRepository extends JpaRepository<Household, UUID> {

    @Query("""
        SELECT hm FROM HouseholdMember hm
        JOIN FETCH hm.user
        JOIN FETCH hm.household
        WHERE hm.household.id = :householdId
    """)
    List<HouseholdMember> findMembersByHouseholdId(@Param("householdId") UUID householdId);

    @Query("""
        SELECT hm FROM HouseholdMember hm
        WHERE hm.id.userId = :userId
    """)
    Optional<HouseholdMember> findMembershipByUserId(@Param("userId") UUID userId);

    @Query("SELECT COUNT(hm) > 0 FROM HouseholdMember hm WHERE hm.household.id = :householdId AND hm.id.userId = :userId")
    boolean existsByIdAndMembersIdUserId(@Param("householdId") UUID householdId, @Param("userId") UUID userId);
}
