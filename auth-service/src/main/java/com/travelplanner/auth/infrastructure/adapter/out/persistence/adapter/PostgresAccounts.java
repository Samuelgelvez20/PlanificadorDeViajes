package com.travelplanner.auth.infrastructure.adapter.out.persistence.adapter;

import com.travelplanner.auth.domain.model.Access;
import com.travelplanner.auth.domain.model.User;
import com.travelplanner.auth.domain.port.out.Accounts;
import java.util.Optional;
import java.util.TreeSet;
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
        return jdbc.sql("""
                WITH created AS (
                    INSERT INTO users (id, email, password_hash) VALUES (?, ?, ?)
                    ON CONFLICT (email) DO NOTHING RETURNING id
                )
                INSERT INTO user_roles (user_id, role_name) SELECT id, 'USER' FROM created
                """)
                .params(user.id(), user.email(), user.passwordHash()).update() == 1;
    }

    @Override
    public Access access(UUID userId) {
        var roles = new TreeSet<String>();
        var permissions = new TreeSet<String>();
        jdbc.sql("""
                SELECT ur.role_name, rp.permission_name
                FROM user_roles ur
                LEFT JOIN role_permissions rp ON rp.role_name = ur.role_name
                WHERE ur.user_id = ?
                """).param(userId).query(row -> {
                    roles.add(row.getString("role_name"));
                    String permission = row.getString("permission_name");
                    if (permission != null) permissions.add(permission);
                });
        return new Access(roles.stream().toList(), permissions.stream().toList());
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
