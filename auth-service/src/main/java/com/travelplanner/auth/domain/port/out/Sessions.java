package com.travelplanner.auth.domain.port.out;

import com.travelplanner.auth.domain.model.User;
import java.util.Optional;

public interface Sessions {
    String create(User user);
    Optional<User> findActive(String refreshToken);
}
