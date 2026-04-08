package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.UserProfileResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class AuthClient {

    private final WebClient webClient;

    @Value("${services.auth-service.users-uri}")
    private String authUsersUri;

    public AuthClient(WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    public Mono<UserProfileResponse> getMyProfile() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> (Jwt) ctx.getAuthentication().getCredentials())
                .flatMap(jwt ->
                        webClient.get()
                                .uri(authUsersUri + "/" + jwt.getSubject())
                                .retrieve()
                                .bodyToMono(UserProfileResponse.class)
                );
    }
}
