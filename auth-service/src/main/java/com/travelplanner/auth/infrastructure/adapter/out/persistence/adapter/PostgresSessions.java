package com.travelplanner.auth.infrastructure.adapter.out.persistence.adapter;

import com.travelplanner.auth.domain.model.User;
import com.travelplanner.auth.domain.port.out.Sessions;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PostgresSessions implements Sessions {
    private final SecureRandom random = new SecureRandom();
    private final JdbcClient jdbc;
    private final long lifetime;

    public PostgresSessions(JdbcClient jdbc, @Value("${app.jwt.refresh-expiration-ms}") long lifetime) {
        this.jdbc = jdbc;
        this.lifetime = lifetime;
    }

    @Override
    public String create(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.sql("""
                INSERT INTO refresh_tokens (token_hash, user_id, expires_at)
                VALUES (?, ?, CURRENT_TIMESTAMP + ? * INTERVAL '1 millisecond')
                """).params(hash(token), user.id(), lifetime).update();
        return token;
    }

    @Override
    public Optional<User> findActive(String refreshToken) {
        return jdbc.sql("""
                SELECT u.id, u.email, u.password_hash
                FROM refresh_tokens t JOIN users u ON u.id = t.user_id
                WHERE t.token_hash = ? AND t.expires_at > CURRENT_TIMESTAMP
                """).param(hash(refreshToken))
                .query((row, index) -> new User(row.getObject("id", UUID.class),
                        row.getString("email"), row.getString("password_hash")))
                .optional();
    }

    private static byte[] hash(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
