package com.travelplanner.auth;

import com.travelplanner.auth.domain.port.in.Authentication;
import com.travelplanner.auth.infrastructure.adapter.in.rest.controller.AuthController;
import com.travelplanner.auth.infrastructure.config.AuthConfig;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(AuthConfig.class)
class AuthControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean Authentication auth;

    @Test
    void loginReturnsBothTokensAndRefreshRequiresAnActiveSession() throws Exception {
        when(auth.login("user@example.org", "password123"))
                .thenReturn(Optional.of(new Authentication.Tokens("access", "refresh")));
        mvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON)
                .content("""
                        {"email":"user@example.org","password":"password123"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(jsonPath("$.refreshToken").value("refresh"));

        when(auth.refresh("refresh")).thenReturn(Optional.of("renewed"));
        mvc.perform(post("/api/v1/auth/refresh").contentType(APPLICATION_JSON)
                .content("""
                        {"refreshToken":"refresh"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("renewed"));
        mvc.perform(post("/api/v1/auth/refresh").contentType(APPLICATION_JSON)
                .content("""
                        {"refreshToken":"invalid"}
                        """))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
