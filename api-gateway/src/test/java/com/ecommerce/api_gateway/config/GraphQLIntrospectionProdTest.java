package com.ecommerce.api_gateway.config;

import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.controller.ProductGraphQLController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

@GraphQlTest(ProductGraphQLController.class)
@ActiveProfiles("prod")
@Import(GraphQLIntrospectionProdTest.SecurityConfig.class)
class GraphQLIntrospectionProdTest {

    @Autowired
    GraphQlTester graphQlTester;

    @MockitoBean
    ProductClient productClient;

    @Test
    void introspection_isDisabled_inProdProfile() {
        graphQlTester.document("{ __schema { types { name } } }")
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());
    }

    @TestConfiguration
    static class SecurityConfig {
        @Bean
        SecurityWebFilterChain testSecurityFilterChain() {
            ServerHttpSecurity http = ServerHttpSecurity.http();
            http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                    .authorizeExchange(ex -> ex.anyExchange().permitAll());
            return http.build();
        }
    }
}
