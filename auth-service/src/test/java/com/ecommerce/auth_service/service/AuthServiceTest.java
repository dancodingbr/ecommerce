package com.ecommerce.auth_service.service;

import com.ecommerce.auth_service.dto.LoginResponse;
import com.ecommerce.auth_service.dto.RegisterRequest;
import com.ecommerce.auth_service.dto.RegisterResponse;
import com.ecommerce.auth_service.dto.UserProfileResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

/**
 * Unit tests for AuthService.
 *
 * WebClient's fluent API uses deeply nested wildcard generics that prevent
 * standard when().thenReturn() stubbing. doReturn().when() bypasses the
 * type-check and is the recommended pattern for WebClient unit tests.
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings("rawtypes")
class AuthServiceTest {

    @Mock
    private WebClient.Builder webClientBuilder;

    @Mock
    private WebClient webClient;

    @Mock
    private WebClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private WebClient.RequestBodySpec requestBodySpec;

    @Mock
    private WebClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @Mock
    private WebClient.RequestHeadersSpec requestHeadersSpec;

    @Mock
    private WebClient.ResponseSpec responseSpec;

    private AuthService authService;

    @BeforeEach
    void setUp() throws Exception {
        when(webClientBuilder.build()).thenReturn(webClient);
        authService = new AuthService(webClientBuilder);
        setField(authService, "tokenUri", "http://keycloak/token");
        setField(authService, "usersUri", "http://keycloak/users");
        setField(authService, "clientId", "test-client");
        setField(authService, "clientSecret", "test-secret");
    }

    private void setField(Object target, String fieldName, String value) throws Exception {
        var field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test
    void generateToken_success_returnsLoginResponse() {
        LoginResponse expected = new LoginResponse("access-tok", "refresh-tok", 300L, "Bearer");

        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
        doReturn(requestHeadersSpec).when(requestBodySpec).body(any());
        doReturn(responseSpec).when(requestHeadersSpec).retrieve();
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(LoginResponse.class)).thenReturn(Mono.just(expected));

        LoginResponse result = authService.generateToken("alice", "secret").block();

        assertThat(result).isNotNull();
        assertThat(result.accessToken()).isEqualTo("access-tok");
        assertThat(result.tokenType()).isEqualTo("Bearer");
    }


    // -------------------------------------------------------------------------
    // toUserMessage — Keycloak error translation
    // -------------------------------------------------------------------------

    @Test
    void toUserMessage_invalidCredentials_returnsGenericMessage() {
        assertThat(AuthService.toUserMessage("Invalid user credentials"))
                .isEqualTo("Invalid username or password.");
    }

    @Test
    void toUserMessage_accountTemporarilyDisabled_returnsLockedMessage() {
        assertThat(AuthService.toUserMessage("Account is temporarily disabled"))
                .contains("temporarily locked");
    }

    @Test
    void toUserMessage_null_returnsGenericMessage() {
        assertThat(AuthService.toUserMessage(null))
                .isEqualTo("Invalid username or password.");
    }

    @Test
    void toUserMessage_blank_returnsGenericMessage() {
        assertThat(AuthService.toUserMessage(""))
                .isEqualTo("Invalid username or password.");
    }

    @Test
    void registerUser_success_returnsRegisterResponse() {
        Map<String, Object> adminTokenMap = Map.of("access_token", "admin-tok");
        ResponseEntity<Void> createdResponse = ResponseEntity.status(201).build();

        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
        // getAdminAccessToken path: .body(formData) → retrieve → bodyToMono(Map)
        doReturn(requestHeadersSpec).when(requestBodySpec).body(any());
        doReturn(responseSpec).when(requestHeadersSpec).retrieve();
        when(responseSpec.bodyToMono(Map.class)).thenReturn(Mono.just(adminTokenMap));
        // registerUser path: .header(auth) → bodyValue(json) → retrieve → onStatus → toBodilessEntity
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        doReturn(requestHeadersSpec).when(requestBodySpec).bodyValue(any());
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity()).thenReturn(Mono.just(createdResponse));

        RegisterRequest request = new RegisterRequest(
                "alice", "pass123", "alice@example.com", "Alice", "Smith");

        RegisterResponse result = authService.registerUser(request).block();

        assertThat(result).isNotNull();
        assertThat(result.message()).isEqualTo("User created successfully.");
    }

    @Test
    void refreshToken_success_returnsNewTokens() {
        LoginResponse expected = new LoginResponse("new-access", "new-refresh", 300L, "Bearer");

        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
        doReturn(requestHeadersSpec).when(requestBodySpec).body(any());
        doReturn(responseSpec).when(requestHeadersSpec).retrieve();
        when(responseSpec.bodyToMono(LoginResponse.class)).thenReturn(Mono.just(expected));

        LoginResponse result = authService.refreshToken("old-refresh-tok").block();

        assertThat(result).isNotNull();
        assertThat(result.accessToken()).isEqualTo("new-access");
    }

    @Test
    void getUserProfile_success_returnsMappedResponse() {
        // Keycloak admin token response
        Map<String, Object> adminTokenMap = Map.of("access_token", "admin-tok");
        // Keycloak user representation — createdTimestamp ~2026-07-15 in epoch ms
        Map<String, Object> keycloakUser = new java.util.HashMap<>();
        keycloakUser.put("id", "user-uuid-123");
        keycloakUser.put("username", "alice");
        keycloakUser.put("email", "alice@example.com");
        keycloakUser.put("firstName", "Alice");
        keycloakUser.put("lastName", "Smith");
        keycloakUser.put("createdTimestamp", 1752624000000L);

        // Stub admin token POST
        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
        doReturn(requestHeadersSpec).when(requestBodySpec).body(any());

        // Stub GET user profile
        doReturn(requestHeadersUriSpec).when(webClient).get();
        doReturn(requestHeadersSpec).when(requestHeadersUriSpec).uri(anyString());
        when(requestHeadersSpec.header(anyString(), anyString())).thenReturn(requestHeadersSpec);

        // Both paths end up on the same requestHeadersSpec mock → retrieve → responseSpec
        doReturn(responseSpec).when(requestHeadersSpec).retrieve();

        // First bodyToMono call = admin token; second = user profile from Keycloak
        when(responseSpec.bodyToMono(Map.class))
                .thenReturn(Mono.just(adminTokenMap))
                .thenReturn(Mono.just(keycloakUser));

        UserProfileResponse result = authService.getUserProfile("user-uuid-123").block();

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo("user-uuid-123");
        assertThat(result.username()).isEqualTo("alice");
        assertThat(result.email()).isEqualTo("alice@example.com");
        assertThat(result.firstName()).isEqualTo("Alice");
        assertThat(result.lastName()).isEqualTo("Smith");
        assertThat(result.memberSince()).isNotBlank();
    }

    @Test
    void getUserProfile_nullCreatedTimestamp_returnsMemberSinceEmpty() {
        Map<String, Object> adminTokenMap = Map.of("access_token", "admin-tok");
        Map<String, Object> keycloakUser = new java.util.HashMap<>();
        keycloakUser.put("id", "user-uuid-456");
        keycloakUser.put("username", "bob");
        keycloakUser.put("email", "bob@example.com");
        keycloakUser.put("firstName", "Bob");
        keycloakUser.put("lastName", "Jones");
        keycloakUser.put("createdTimestamp", null); // null timestamp

        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
        doReturn(requestHeadersSpec).when(requestBodySpec).body(any());
        doReturn(requestHeadersUriSpec).when(webClient).get();
        doReturn(requestHeadersSpec).when(requestHeadersUriSpec).uri(anyString());
        when(requestHeadersSpec.header(anyString(), anyString())).thenReturn(requestHeadersSpec);
        doReturn(responseSpec).when(requestHeadersSpec).retrieve();
        when(responseSpec.bodyToMono(Map.class))
                .thenReturn(Mono.just(adminTokenMap))
                .thenReturn(Mono.just(keycloakUser));

        UserProfileResponse result = authService.getUserProfile("user-uuid-456").block();

        assertThat(result).isNotNull();
        assertThat(result.memberSince()).isEmpty();
    }

    @Test
    void getUserProfile_onError_returnsEmptyProfileGracefully() {
        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(any())).thenReturn(requestBodySpec);
        doReturn(requestHeadersSpec).when(requestBodySpec).body(any());
        doReturn(responseSpec).when(requestHeadersSpec).retrieve();
        when(responseSpec.bodyToMono(Map.class)).thenReturn(Mono.error(new RuntimeException("403 Forbidden")));

        UserProfileResponse result = authService.getUserProfile("user-uuid-789").block();

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo("user-uuid-789");
        assertThat(result.memberSince()).isEmpty();
    }
}
