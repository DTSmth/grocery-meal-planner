package com.grocery.planner.service;

import com.grocery.planner.exception.GroceryAppException;
import com.grocery.planner.model.Household;
import com.grocery.planner.model.HouseholdMember;
import com.grocery.planner.model.User;
import com.grocery.planner.repository.HouseholdMemberRepository;
import com.grocery.planner.repository.HouseholdRepository;
import com.grocery.planner.repository.UserRepository;
import com.grocery.planner.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepo;
    private final HouseholdRepository householdRepo;
    private final HouseholdMemberRepository memberRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public record RegisterRequest(String email, String password, String displayName) {}
    public record AuthResult(String token, String email, String displayName) {}

    @Transactional
    public AuthResult register(RegisterRequest req) {
        if (userRepo.existsByEmail(req.email())) {
            throw new GroceryAppException("Email already registered");
        }

        User user = userRepo.save(User.builder()
                .email(req.email())
                .passwordHash(passwordEncoder.encode(req.password()))
                .displayName(req.displayName())
                .build());

        // Every new user gets their own household
        Household household = householdRepo.save(Household.builder()
                .name(req.displayName() + "'s Kitchen")
                .build());

        memberRepo.save(HouseholdMember.builder()
                .id(new HouseholdMember.HouseholdMemberId(user.getId(), household.getId()))
                .user(user)
                .household(household)
                .role("owner")
                .build());

        String token = jwtUtil.generateToken(user.getId(), household.getId(), "owner");
        return new AuthResult(token, user.getEmail(), user.getDisplayName());
    }

    public AuthResult login(String email, String password) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new GroceryAppException("Invalid credentials"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new GroceryAppException("Invalid credentials");
        }

        HouseholdMember membership = memberRepo.findByIdUserId(user.getId())
                .orElseThrow(() -> new GroceryAppException("No household found for user"));

        String token = jwtUtil.generateToken(user.getId(), membership.getId().getHouseholdId(),
                membership.getRole());
        return new AuthResult(token, user.getEmail(), user.getDisplayName());
    }
}
