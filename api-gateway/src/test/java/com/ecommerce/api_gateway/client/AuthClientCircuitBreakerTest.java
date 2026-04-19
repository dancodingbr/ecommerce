package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.UserProfileResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthClientCircuitBreakerTest {

    @Mock @SuppressWarnings("rawtypes")
    private ReactiveCircuitBreakerFactory factory;

    @Mock
    private ReactiveCircuitBreaker circuitBreaker;

    @Mock
    private WebClient.Builder builder;

    @Mock
    private WebClient webClient;

    @Mock @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersUriSpec uriSpec;

    @Mock @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersSpec headersSpec;

    @Mock
    private WebClient.ResponseSpec responseSpec;

    private AuthClient authClient;
    private Jwt mockJwt;

    @BeforeEach
    void setUp() {
        when(builder.build()).thenReturn(webClient);
        when(factory.create("auth-service")).thenReturn(circuitBreaker);
        authClient = new AuthClient(builder, factory);
        ReflectionTestUtils.setField(authClient, "authUsersUri",
                "http://auth-service:8081/auth/users");

        mockJwt = mock(Jwt.class);
        when(mockJwt.getSubject()).thenReturn("user-123");
    }

    private Mono<org.springframework.security.core.context.SecurityContext> securityContext() {
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(mockJwt);
        return Mono.just(new SecurityContextImpl(authentication));
    }

    @SuppressWarnings("unchecked")
    @Test
    void getMyProfile_whenCircuitOpen_propagatesError() {
        when(webClient.get()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(UserProfileResponse.class)).thenReturn(Mono.empty());
        when(circuitBreaker.run(any(Mono.class), any()))
                .thenReturn(Mono.error(new RuntimeException("circuit open")));

        StepVerifier.create(
                authClient.getMyProfile()
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(securityContext()))
        )
                .expectError()
                .verify();
    }

    @SuppressWarnings("unchecked")
    @Test
    void getMyProfile_whenServiceResponds_returnsMappedResult() {
        UserProfileResponse profile = new UserProfileResponse(
                "user-123", "alice", "alice@example.com", "Alice", "Smith", "Jan 2026");
        when(webClient.get()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(UserProfileResponse.class)).thenReturn(Mono.just(profile));
        when(circuitBreaker.run(any(Mono.class), any())).thenAnswer(inv -> inv.getArgument(0));

        StepVerifier.create(
                authClient.getMyProfile()
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(securityContext()))
        )
                .expectNext(profile)
                .verifyComplete();
    }
}
