package com.grocery.planner.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class AuthenticatedUser {
    private final UUID userId;
    private final UUID householdId;
    private final String role;
}
