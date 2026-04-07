package com.ecommerce.auth_service.controller;

import com.ecommerce.auth_service.dto.LoginRequest;
import com.ecommerce.auth_service.dto.LoginResponse;
import com.ecommerce.auth_service.dto.RefreshTokenRequest;
import com.ecommerce.auth_service.dto.RegisterRequest;
import com.ecommerce.auth_service.dto.RegisterResponse;
import com.ecommerce.auth_service.dto.UserProfileResponse;
import com.ecommerce.auth_service.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@WebFluxTest(AuthController.class)
@AutoConfigureWebTestClient
class AuthControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private AuthService authService;

    // -------------------------------------------------------------------------
    // POST /auth/login
    // -------------------------------------------------------------------------

    @Test
    void login_success_returns200() {
        LoginResponse loginResponse = new LoginResponse("access-tok", "refresh-tok", 300L, "Bearer");

        when(authService.generateToken(anyString(), anyString()))
                .thenReturn(Mono.just(loginResponse));

        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new LoginRequest("alice", "secret"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.access_token").isEqualTo("access-tok")
                .jsonPath("$.refresh_token").isEqualTo("refresh-tok")
                .jsonPath("$.token_type").isEqualTo("Bearer");
    }

    // -------------------------------------------------------------------------
    // POST /auth/register
    // -------------------------------------------------------------------------

    @Test
    void register_success_returns200() {
        RegisterResponse registerResponse = new RegisterResponse("User created successfully.");

        when(authService.registerUser(new RegisterRequest(
                "alice", "pass123", "alice@example.com", "Alice", "Smith")))
                .thenReturn(Mono.just(registerResponse));

        webTestClient.post().uri("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new RegisterRequest("alice", "pass123", "alice@example.com", "Alice", "Smith"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.message").isEqualTo("User created successfully.");
    }

    // -------------------------------------------------------------------------
    // POST /auth/refresh
    // -------------------------------------------------------------------------

    @Test
    void refresh_success_returns200() {
        LoginResponse refreshed = new LoginResponse("new-access", "new-refresh", 300L, "Bearer");

        when(authService.refreshToken(anyString()))
                .thenReturn(Mono.just(refreshed));

        webTestClient.post().uri("/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new RefreshTokenRequest("old-refresh-tok"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.access_token").isEqualTo("new-access")
                .jsonPath("$.refresh_token").isEqualTo("new-refresh");
    }

    // -------------------------------------------------------------------------
    // GET /auth/users/{userId}
    // -------------------------------------------------------------------------

    @Test
    void getUserProfile_success_returns200() {
        UserProfileResponse profile = new UserProfileResponse(
                "user-uuid-123", "alice", "alice@example.com", "Alice", "Smith", "Jan 2026");

        when(authService.getUserProfile("user-uuid-123"))
                .thenReturn(Mono.just(profile));

        webTestClient.get().uri("/auth/users/user-uuid-123")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo("user-uuid-123")
                .jsonPath("$.username").isEqualTo("alice")
                .jsonPath("$.memberSince").isEqualTo("Jan 2026");
    }
}
