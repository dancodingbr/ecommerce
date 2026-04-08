package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.AuthClient;
import com.ecommerce.api_gateway.dto.UserProfileResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.when;

@GraphQlTest(UserProfileGraphQLController.class)
@Import(TestSecurityConfig.class)
class UserProfileGraphQLControllerTest {

    @Autowired
    GraphQlTester graphQlTester;

    @MockitoBean
    AuthClient authClient;

    @Test
    void me_query_returnsUserProfile() {
        UserProfileResponse profile = new UserProfileResponse(
                "user-uuid-123", "alice", "alice@example.com", "Alice", "Smith", "Jan 2026");
        when(authClient.getMyProfile()).thenReturn(Mono.just(profile));

        graphQlTester.document("""
                query {
                    me {
                        id
                        username
                        email
                        firstName
                        lastName
                        memberSince
                    }
                }
                """)
                .execute()
                .path("me.username").entity(String.class).isEqualTo("alice")
                .path("me.memberSince").entity(String.class).isEqualTo("Jan 2026")
                .path("me.firstName").entity(String.class).isEqualTo("Alice");
    }

    @Test
    void me_query_unauthenticated_returnsNull() {
        when(authClient.getMyProfile()).thenReturn(Mono.empty());

        graphQlTester.document("""
                query {
                    me {
                        username
                    }
                }
                """)
                .execute()
                .path("me")
                .valueIsNull();
    }
}
