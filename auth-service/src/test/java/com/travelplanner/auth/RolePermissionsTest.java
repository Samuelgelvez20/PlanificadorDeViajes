package com.travelplanner.auth;

import com.travelplanner.auth.domain.port.in.Authentication;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
@EnabledIfEnvironmentVariable(named = "PLA57_INTEGRATION", matches = "true")
class RolePermissionsTest {
    @Autowired Authentication auth;
    @Autowired JdbcClient jdbc;
    @Value("${app.jwt.secret}") String secret;

    @Test
    void loginAndRefreshUseCurrentGrantsWithoutDuplicatingPermissions() {
        String email = UUID.randomUUID() + "@example.org";
        String password = UUID.randomUUID().toString();
        assertTrue(auth.register(email, password));
        var tokens = auth.login(email, password).orElseThrow();
        var parser = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret))).build();
        var initial = parser.parseSignedClaims(tokens.accessToken()).getPayload();
        assertEquals(List.of("USER"), initial.get("roles"));
        assertEquals(List.of("TRIP_READ", "TRIP_WRITE_OWN"), initial.get("permissions"));

        UUID id = UUID.fromString(initial.getSubject());
        grant(id, "COLLABORATOR");
        var shared = parser.parseSignedClaims(auth.refresh(tokens.refreshToken()).orElseThrow()).getPayload();
        assertEquals(List.of("COLLABORATOR", "USER"), shared.get("roles"));
        assertEquals(List.of("ACTIVITY_CREATE", "ACTIVITY_UPDATE", "TRIP_READ", "TRIP_WRITE_OWN"),
                shared.get("permissions"));

        jdbc.sql("DELETE FROM user_roles WHERE user_id = ?").param(id).update();
        grant(id, "ADMIN");
        var admin = parser.parseSignedClaims(auth.refresh(tokens.refreshToken()).orElseThrow()).getPayload();
        assertEquals(List.of("ADMIN"), admin.get("roles"));
        assertEquals(List.of("ROLE_ASSIGN", "USER_MANAGE"), admin.get("permissions"));

        jdbc.sql("DELETE FROM user_roles WHERE user_id = ?").param(id).update();
        grant(id, "AGENT");
        var agent = parser.parseSignedClaims(auth.refresh(tokens.refreshToken()).orElseThrow()).getPayload();
        assertEquals(List.of("AGENT"), agent.get("roles"));
        assertEquals(List.of(), agent.get("permissions"));
    }

    private void grant(UUID id, String role) {
        jdbc.sql("INSERT INTO user_roles (user_id, role_name) VALUES (?, ?)").params(id, role).update();
    }
}
