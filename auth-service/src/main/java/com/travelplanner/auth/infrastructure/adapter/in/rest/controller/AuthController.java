package com.travelplanner.auth.infrastructure.adapter.in.rest.controller;

import com.travelplanner.auth.domain.port.in.Authentication;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final Authentication auth;

    public AuthController(Authentication auth) {
        this.auth = auth;
    }

    public record Request(@NotBlank @Email @Size(max = 254) String email,
                          @NotBlank @Size(min = 8, max = 72) String password) {
        void validatePassword() {
            if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds 72 bytes");
            }
        }
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody Request request) {
        request.validatePassword();
        if (!auth.register(request.email(), request.password())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
    }

    @PostMapping("/login")
    public Map<String, String> login(@Valid @RequestBody Request request) {
        request.validatePassword();
        String token = auth.login(request.email(), request.password())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        return Map.of("accessToken", token);
    }
}
