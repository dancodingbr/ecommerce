package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.AuthClient;
import com.ecommerce.api_gateway.dto.UserProfileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

@Controller
@RequiredArgsConstructor
public class UserProfileGraphQLController {

    private final AuthClient authClient;

    @QueryMapping
    public Mono<UserProfileResponse> me() {
        return authClient.getMyProfile();
    }
}
