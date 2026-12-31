package com.travelplanner.auth.infrastructure.config;

import com.travelplanner.auth.application.usecase.Authenticate;
import com.travelplanner.auth.domain.port.in.Authentication;
import com.travelplanner.auth.domain.port.out.Accounts;
import com.travelplanner.auth.domain.port.out.Credentials;
import com.travelplanner.auth.domain.port.out.Sessions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class AuthConfig {
    @Bean
    Authentication authentication(Accounts accounts, Credentials credentials, Sessions sessions) {
        return new Authenticate(accounts, credentials, sessions);
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/refresh").permitAll()
                        .requestMatchers("/actuator/health", "/error").permitAll()
                        .anyRequest().denyAll())
                .build();
    }
}
