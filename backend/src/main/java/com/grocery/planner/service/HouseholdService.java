package com.grocery.planner.service;

import com.grocery.planner.exception.GroceryAppException;
import com.grocery.planner.exception.ResourceNotFoundException;
import com.grocery.planner.model.*;
import com.grocery.planner.repository.*;
import com.grocery.planner.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class HouseholdService {

    private final HouseholdRepository householdRepo;
    private final HouseholdMemberRepository memberRepo;
    private final HouseholdInvitationRepository invitationRepo;
    private final UserRepository userRepo;
    private final JwtUtil jwtUtil;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Transactional(readOnly = true)
    public List<HouseholdMember> getMembers(UUID householdId) {
        return memberRepo.findByIdHouseholdId(householdId);
    }

    @Transactional
    public HouseholdInvitation invite(UUID householdId) {
        Household household = householdRepo.findById(householdId)
                .orElseThrow(() -> new ResourceNotFoundException("Household not found"));

        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        HouseholdInvitation inv = HouseholdInvitation.builder()
                .household(household)
                .token(token)
                .expiresAt(Instant.now().plus(48, ChronoUnit.HOURS))
                .build();

        HouseholdInvitation saved = invitationRepo.save(inv);
        log.info("household.invite household={} token={}", householdId, token);
        return saved;
    }

    /**
     * Accepts a household invitation.
     * @return new JWT containing the updated household_id
     */
    @Transactional
    public String acceptInvitation(String token, UUID userId) {
        HouseholdInvitation inv = invitationRepo.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found"));

        if (inv.isExpired()) throw new GroceryAppException("Invitation has expired — ask for a new one");
        if (inv.isAccepted()) throw new GroceryAppException("Invitation already accepted");

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Remove from old household if any
        memberRepo.findByIdUserId(userId).ifPresent(memberRepo::delete);

        // Join new household
        UUID householdId = inv.getHousehold().getId();
        memberRepo.save(HouseholdMember.builder()
                .id(new HouseholdMember.HouseholdMemberId(userId, householdId))
                .user(user)
                .household(inv.getHousehold())
                .role("member")
                .build());

        inv.setAcceptedAt(Instant.now());
        invitationRepo.save(inv);

        // Issue fresh JWT with updated household_id
        return jwtUtil.generateToken(userId, householdId, "member");
    }
}
