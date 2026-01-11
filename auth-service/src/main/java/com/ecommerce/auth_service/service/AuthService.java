package com.ecommerce.auth_service.service;

import com.ecommerce.auth_service.dto.LoginResponse;
import com.ecommerce.auth_service.dto.RegisterRequest;
import com.ecommerce.auth_service.dto.RegisterResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {

    private final WebClient webClient;

    @Value("${keycloak.token-uri}")
    private String tokenUri;

    @Value("${keycloak.users-uri}")
    private String usersUri;

    @Value("${keycloak.client-id}")
    private String clientId;

    @Value("${keycloak.client-secret}")
    private String clientSecret;

    public AuthService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public Mono<LoginResponse> generateToken(String username, String password) {
        return webClient.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData("grant_type", "password")
                        .with("client_id", clientId)
                        .with("client_secret", clientSecret)
                        .with("username", username)
                        .with("password", password))
                .retrieve()
                .bodyToMono(LoginResponse.class);
    }

    public Mono<RegisterResponse> registerUser(RegisterRequest registerRequest) {
        // Construct the Keycloak User Representation JSON
        Map<String, Object> keycloakUserRepresentation = Map.of(
                "username", registerRequest.username(),
                "email", registerRequest.email(),
                "firstName", registerRequest.firstName(),
                "lastName", registerRequest.lastName(),
                "enabled", true,
                "credentials", List.of(Map.of(
                        "type", "password",
                        "value", registerRequest.password(),
                        "temporary", false
                ))
        );

        return getAdminAccessToken()
                .flatMap(token ->
                        webClient.post()
                            .uri(usersUri)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + token)
                            .bodyValue(keycloakUserRepresentation)
                            .retrieve()
                            .onStatus(status -> status.value() == 409, response ->
                                Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists.")))
                            .toBodilessEntity() // Keycloak returns 201 with no body
                                .map(responseEntity -> {
                                    return new RegisterResponse("User created successfully.");
                                })
                );
    }

    private Mono<String> getAdminAccessToken() {
        // Get the "Service Account" token (The Admin Token)
        return webClient.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData("grant_type", "client_credentials")
                        .with("client_id", clientId)
                        .with("client_secret", clientSecret))
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> (String) response.get("access_token"));
    }

    public Mono<LoginResponse> refreshToken(String refreshToken) {
        return webClient.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData("grant_type", "refresh_token")
                        .with("client_id", clientId)
                        .with("client_secret", clientSecret)
                        .with("refresh_token", refreshToken))
                .retrieve()
                .bodyToMono(LoginResponse.class);
    }

}
