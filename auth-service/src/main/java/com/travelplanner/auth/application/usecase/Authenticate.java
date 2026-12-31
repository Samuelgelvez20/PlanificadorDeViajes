package com.travelplanner.auth.application.usecase;

import com.travelplanner.auth.domain.model.User;
import com.travelplanner.auth.domain.port.in.Authentication;
import com.travelplanner.auth.domain.port.out.Accounts;
import com.travelplanner.auth.domain.port.out.Credentials;
import com.travelplanner.auth.domain.port.out.Sessions;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public record Authenticate(Accounts accounts, Credentials credentials, Sessions sessions) implements Authentication {
    @Override
    public boolean register(String email, String password) {
        return accounts.insert(new User(UUID.randomUUID(), email.toLowerCase(Locale.ROOT),
                credentials.hash(password)));
    }

    @Override
    public Optional<Tokens> login(String email, String password) {
        return accounts.find(email.toLowerCase(Locale.ROOT))
                .filter(user -> credentials.matches(password, user.passwordHash()))
                .map(user -> new Tokens(issue(user), sessions.create(user)));
    }

    @Override
    public Optional<String> refresh(String refreshToken) {
        return sessions.findActive(refreshToken).map(this::issue);
    }

    private String issue(User user) {
        return credentials.issue(user, accounts.access(user.id()));
    }
}
