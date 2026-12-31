package com.travelplanner.auth.domain.port.out;

import com.travelplanner.auth.domain.model.Access;
import com.travelplanner.auth.domain.model.User;

public interface Credentials {
    String hash(String password);
    boolean matches(String password, String hash);
    String issue(User user, Access access);
}
