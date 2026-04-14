package com.ecommerce.api_gateway.config;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.cloud.discovery.enabled=false",
                "spring.main.allow-bean-definition-overriding=true",
                "eureka.client.enabled=false"
        }
)
@Testcontainers(disabledWithoutDocker = true)
@Import(RateLimiterIntegrationTest.IntegrationTestConfig.class)
class RateLimiterIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static GenericContainer<?> redis =
            new GenericContainer<>(DockerImageName.parse("redis:alpine"))
                    .withExposedPorts(6379);

    static WireMockServer wireMock;

    @BeforeAll
    static void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();
        wireMock.stubFor(get(urlPathEqualTo("/api/products/test"))
                .willReturn(aResponse().withStatus(200).withBody("ok")));
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> "");
        // Disable OAuth2 issuer resolution by pointing to a non-existent URI
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",
                () -> "http://localhost:0/realms/test");
    }

    @LocalServerPort
    int port;

    @Autowired
    ReactiveRedisConnectionFactory connectionFactory;

    WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        connectionFactory.getReactiveConnection().serverCommands().flushAll().block();
        webTestClient = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void rateLimiter_firstRequest_succeeds() {
        webTestClient.get().uri("/api/products/test")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void rateLimiter_exceedingLimit_returns429() {
        // With burstCapacity=1 and replenishRate=1, the second immediate request must be rate-limited
        webTestClient.get().uri("/api/products/test")
                .exchange()
                .expectStatus().isOk();

        webTestClient.get().uri("/api/products/test")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @TestConfiguration
    static class IntegrationTestConfig {

        /** Permit all, no OAuth2 — keeps the test context self-contained. */
        @Bean
        SecurityWebFilterChain testSecurityFilterChain(ServerHttpSecurity http) {
            return http
                    .csrf(ServerHttpSecurity.CsrfSpec::disable)
                    .authorizeExchange(ex -> ex.anyExchange().permitAll())
                    .build();
        }

        /**
         * Overrides the production standardRateLimiter bean (by name) with a 1 req/s limit
         * so the test can trigger 429 on the second request.
         * Requires spring.main.allow-bean-definition-overriding=true.
         */
        @Bean
        @Primary
        RedisRateLimiter standardRateLimiter() {
            return new RedisRateLimiter(1, 1);
        }

        /** Single test route pointing to WireMock — avoids lb:// Eureka dependency. */
        @Bean
        RouteLocator routes(RouteLocatorBuilder builder,
                                      KeyResolver keyResolver,
                                      @Qualifier("standardRateLimiter") RedisRateLimiter standardRateLimiter) {
            return builder.routes()
                    .route("test_products_route", r -> r
                            .path("/api/products/**")
                            .filters(f -> f
                                    .requestRateLimiter(c -> {
                                        c.setRateLimiter(standardRateLimiter);
                                        c.setKeyResolver(keyResolver);
                                    }))
                            .uri("http://localhost:" + wireMock.port()))
                    .build();
        }
    }
}
