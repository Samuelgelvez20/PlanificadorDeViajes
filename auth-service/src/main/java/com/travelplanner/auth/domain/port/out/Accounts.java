package com.travelplanner.auth.domain.port.out;

import com.travelplanner.auth.domain.model.Access;
import com.travelplanner.auth.domain.model.User;
import java.util.Optional;
import java.util.UUID;

public interface Accounts {
    Access access(UUID userId);
    boolean insert(User user);
    Optional<User> find(String email);
}
