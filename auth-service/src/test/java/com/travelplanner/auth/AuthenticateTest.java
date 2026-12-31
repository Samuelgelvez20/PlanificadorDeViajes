package com.travelplanner.auth;

import com.travelplanner.auth.application.usecase.Authenticate;
import com.travelplanner.auth.domain.model.User;
import com.travelplanner.auth.domain.port.out.Accounts;
import com.travelplanner.auth.infrastructure.adapter.out.security.JwtCredentials;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthenticateTest {
    @Test
    void registersOnceAndSignsOnlyForValidCredentials() {
        byte[] key = Jwts.SIG.HS256.key().build().getEncoded();
        var credentials = new JwtCredentials(Base64.getEncoder().encodeToString(key), 900000);
        var accounts = new Accounts() {
            User saved;

            public boolean insert(User user) {
                if (find(user.email()).isPresent()) return false;
                saved = user;
                return true;
            }

            public Optional<User> find(String email) {
                return Optional.ofNullable(saved).filter(user -> user.email().equals(email));
            }
        };
        var auth = new Authenticate(accounts, credentials);
        String email = "user@example.org";
        assertTrue(auth.register("User@example.org", "password123"));
        assertFalse(auth.register(email, "password456"));
        assertNotEquals("password123", accounts.saved.passwordHash());
        assertTrue(auth.login(email, "password456").isEmpty());
        var claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(key)).build()
                .parseSignedClaims(auth.login(email, "password123").orElseThrow()).getPayload();
        assertEquals(accounts.saved.id().toString(), claims.getSubject());
        assertEquals(email, claims.get("email"));
    }
}
