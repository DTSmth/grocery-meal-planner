package com.grocery.planner.controller;

import com.grocery.planner.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    record RegisterBody(
            @Email @NotBlank String email,
            @Size(min = 8) @NotBlank String password,
            @NotBlank String displayName) {}

    record LoginBody(
            @Email @NotBlank String email,
            @NotBlank String password) {}

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterBody body) {
        var result = authService.register(
                new AuthService.RegisterRequest(body.email(), body.password(), body.displayName()));
        return ResponseEntity.ok(result);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginBody body) {
        var result = authService.login(body.email(), body.password());
        return ResponseEntity.ok(result);
    }
}
