package com.grocery.planner.controller;

import com.grocery.planner.model.HouseholdInvitation;
import com.grocery.planner.model.HouseholdMember;
import com.grocery.planner.security.AuthenticatedUser;
import com.grocery.planner.service.HouseholdService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/household")
@RequiredArgsConstructor
public class HouseholdController {

    private final HouseholdService householdService;

    @GetMapping
    public HouseholdResponse getHousehold(@AuthenticationPrincipal AuthenticatedUser user) {
        List<MemberResponse> members = householdService.getMembers(user.getHouseholdId()).stream()
                .map(MemberResponse::from).toList();
        return new HouseholdResponse(user.getHouseholdId(), members);
    }

    @GetMapping("/members")
    public List<MemberResponse> getMembers(@AuthenticationPrincipal AuthenticatedUser user) {
        return householdService.getMembers(user.getHouseholdId()).stream()
                .map(MemberResponse::from).toList();
    }

    @PostMapping("/invite")
    public ResponseEntity<Map<String, String>> invite(@AuthenticationPrincipal AuthenticatedUser user) {
        HouseholdInvitation inv = householdService.invite(user.getHouseholdId());
        return ResponseEntity.ok(Map.of(
                "token", inv.getToken(),
                "message", "Invitation created"
        ));
    }

    @PostMapping("/invitations/{token}/accept")
    public ResponseEntity<Map<String, String>> accept(@PathVariable String token,
                                                      @AuthenticationPrincipal AuthenticatedUser user) {
        String newToken = householdService.acceptInvitation(token, user.getUserId());
        return ResponseEntity.ok(Map.of(
                "message", "Joined household",
                "newToken", newToken
        ));
    }

    record HouseholdResponse(UUID id, List<MemberResponse> members) {}

    record MemberResponse(UUID userId, String email, String displayName, String role) {
        static MemberResponse from(HouseholdMember m) {
            return new MemberResponse(
                    m.getUser().getId(),
                    m.getUser().getEmail(),
                    m.getUser().getDisplayName(),
                    m.getRole()
            );
        }
    }
}
