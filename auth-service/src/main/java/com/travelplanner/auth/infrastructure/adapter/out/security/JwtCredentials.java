package com.travelplanner.auth.infrastructure.adapter.out.security;

import com.travelplanner.auth.domain.model.Access;
import com.travelplanner.auth.domain.model.User;
import com.travelplanner.auth.domain.port.out.Credentials;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class JwtCredentials implements Credentials {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecretKey key;
    private final long lifetime;

    public JwtCredentials(@Value("${app.jwt.secret}") String secret,
                          @Value("${app.jwt.access-expiration-ms}") long lifetime) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.lifetime = lifetime;
    }

    public String hash(String password) {
        return encoder.encode(password);
    }

    public boolean matches(String password, String hash) {
        return encoder.matches(password, hash);
    }

    public String issue(User user, Access access) {
        Instant now = Instant.now();
        return Jwts.builder().subject(user.id().toString())
                .id(UUID.randomUUID().toString())
                .claim("email", user.email())
                .claim("roles", access.roles())
                .claim("permissions", access.permissions())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(lifetime)))
                .signWith(key, Jwts.SIG.HS256).compact();
    }
}
