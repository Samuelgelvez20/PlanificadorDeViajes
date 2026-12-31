package com.travelplanner.auth.domain.port.in;

import java.util.Optional;

public interface Authentication {
    boolean register(String email, String password);
    record Tokens(String accessToken, String refreshToken) {}

    Optional<Tokens> login(String email, String password);
    Optional<String> refresh(String refreshToken);
}
