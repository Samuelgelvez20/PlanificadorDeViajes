package com.travelplanner.auth;

import com.travelplanner.auth.application.usecase.Authenticate;
import com.travelplanner.auth.domain.model.User;
import com.travelplanner.auth.domain.port.out.Accounts;
import com.travelplanner.auth.infrastructure.adapter.out.security.JwtCredentials;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Base64;
import java.util.Optional;
import com.travelplanner.auth.domain.port.out.Sessions;
import static org.mockito.Mockito.*;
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
        var sessions = mock(Sessions.class);
        var auth = new Authenticate(accounts, credentials, sessions);
        String email = "user@example.org";
        assertTrue(auth.register("User@example.org", "password123"));
        assertFalse(auth.register(email, "password456"));
        assertNotEquals("password123", accounts.saved.passwordHash());
        assertTrue(auth.login(email, "password456").isEmpty());
        when(sessions.create(accounts.saved)).thenReturn("refresh");
        var tokens = auth.login(email, "password123").orElseThrow();
        assertEquals("refresh", tokens.refreshToken());
        var parser = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(key)).build();
        var claims = parser.parseSignedClaims(tokens.accessToken()).getPayload();
        assertEquals(900000, claims.getExpiration().getTime() - claims.getIssuedAt().getTime());
        when(sessions.findActive("refresh")).thenReturn(Optional.of(accounts.saved));
        String renewed = auth.refresh(tokens.refreshToken()).orElseThrow();
        assertNotEquals(tokens.accessToken(), renewed);
        assertEquals(claims.getSubject(), parser.parseSignedClaims(renewed).getPayload().getSubject());
        assertTrue(auth.refresh("invalid").isEmpty());
        assertEquals(accounts.saved.id().toString(), claims.getSubject());
        assertEquals(email, claims.get("email"));
    }
}
