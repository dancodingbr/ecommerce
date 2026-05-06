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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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

    @Test
    void login_invalidCredentials_returns401WithDetail() {
        when(authService.generateToken(anyString(), anyString()))
                .thenReturn(Mono.error(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid username or password.")));

        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new LoginRequest("alice", "wrongpass"))
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.detail").isEqualTo("Invalid username or password.");
    }

    @Test
    void login_accountLocked_returns401WithLockedDetail() {
        when(authService.generateToken(anyString(), anyString()))
                .thenReturn(Mono.error(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Your account has been temporarily locked due to too many failed login attempts. Please try again later.")));

        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new LoginRequest("homer", "simpsons"))
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.detail").value(msg ->
                        assertThat((String) msg).contains("temporarily locked"));
    }

    // -------------------------------------------------------------------------
    // POST /auth/register
    // -------------------------------------------------------------------------

    @Test
    void register_success_returns200() {
        RegisterResponse registerResponse = new RegisterResponse("User created successfully.");

        when(authService.registerUser(new RegisterRequest(
                "alice", "pass1234", "alice@example.com", "Alice", "Smith")))
                .thenReturn(Mono.just(registerResponse));

        webTestClient.post().uri("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new RegisterRequest("alice", "pass1234", "alice@example.com", "Alice", "Smith"))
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
    // POST /auth/login — validation → 400 ProblemDetail
    // -------------------------------------------------------------------------

    @Test
    void login_withBlankUsername_returnsProblemDetail() {
        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyValue(new LoginRequest("", "secret"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.title").isEqualTo("Bad Request")
                .jsonPath("$.errors").isArray()
                .jsonPath("$.errors[0].field").isEqualTo("username");
    }

    @Test
    void login_withBlankPassword_returns400() {
        webTestClient.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new LoginRequest("alice", ""))
                .exchange()
                .expectStatus().isBadRequest();
    }

    // -------------------------------------------------------------------------
    // POST /auth/register — validation
    // -------------------------------------------------------------------------

    @Test
    void register_withBlankUsername_returns400() {
        webTestClient.post().uri("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new RegisterRequest("", "password1", "alice@example.com", "Alice", "Smith"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void register_withInvalidEmail_returns400() {
        webTestClient.post().uri("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new RegisterRequest("alice", "password1", "not-an-email", "Alice", "Smith"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void register_withPasswordTooShort_returns400() {
        webTestClient.post().uri("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new RegisterRequest("alice", "short", "alice@example.com", "Alice", "Smith"))
                .exchange()
                .expectStatus().isBadRequest();
    }

    // -------------------------------------------------------------------------
    // POST /auth/register — conflict → 409 ProblemDetail
    // -------------------------------------------------------------------------

    @Test
    void register_conflict_returns409ProblemDetail() {
        when(authService.registerUser(any()))
                .thenReturn(Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists.")));

        webTestClient.post().uri("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyValue(new RegisterRequest("alice", "pass1234", "alice@example.com", "Alice", "Smith"))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.detail").isEqualTo("Username already exists.");
    }

    // -------------------------------------------------------------------------
    // POST /auth/refresh — validation
    // -------------------------------------------------------------------------

    @Test
    void refresh_withBlankToken_returns400() {
        webTestClient.post().uri("/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new RefreshTokenRequest(""))
                .exchange()
                .expectStatus().isBadRequest();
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
