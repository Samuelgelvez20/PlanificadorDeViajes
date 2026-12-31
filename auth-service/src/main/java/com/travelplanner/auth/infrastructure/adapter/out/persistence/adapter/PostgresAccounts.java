package com.travelplanner.auth.infrastructure.adapter.out.persistence.adapter;

import com.travelplanner.auth.domain.model.User;
import com.travelplanner.auth.domain.port.out.Accounts;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PostgresAccounts implements Accounts {
    private final JdbcClient jdbc;

    public PostgresAccounts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean insert(User user) {
        return jdbc.sql("INSERT INTO users (id, email, password_hash) VALUES (?, ?, ?) ON CONFLICT (email) DO NOTHING")
                .params(user.id(), user.email(), user.passwordHash()).update() == 1;
    }

    @Override
    public Optional<User> find(String email) {
        return jdbc.sql("SELECT id, email, password_hash FROM users WHERE email = ?")
                .param(email)
                .query((row, index) -> new User(row.getObject("id", UUID.class),
                        row.getString("email"), row.getString("password_hash")))
                .optional();
    }
}
