package com.travelplanner.auth.domain.port.in;

import java.util.Optional;

public interface Authentication {
    boolean register(String email, String password);
    Optional<String> login(String email, String password);
}
