package com.travelplanner.auth.domain.port.out;

import com.travelplanner.auth.domain.model.User;
import java.util.Optional;

public interface Accounts {
    boolean insert(User user);
    Optional<User> find(String email);
}
