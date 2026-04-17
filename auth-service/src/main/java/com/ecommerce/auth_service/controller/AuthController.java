package com.ecommerce.auth_service.controller;

import com.ecommerce.auth_service.dto.LoginRequest;
import com.ecommerce.auth_service.dto.LoginResponse;
import com.ecommerce.auth_service.dto.RefreshTokenRequest;
import com.ecommerce.auth_service.dto.RegisterRequest;
import com.ecommerce.auth_service.dto.RegisterResponse;
import com.ecommerce.auth_service.dto.UserProfileResponse;
import com.ecommerce.auth_service.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login") // This maps to /auth/login at the Gateway level
    public Mono<ResponseEntity<LoginResponse>> login(@Valid @RequestBody LoginRequest loginRequest) {
        return authService.generateToken(loginRequest.username(), loginRequest.password())
                .map(loginResponse -> ResponseEntity.ok(loginResponse));
    }

    @PostMapping("/refresh")
    public Mono<ResponseEntity<LoginResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refreshToken(request.refreshToken())
                .map(loginResponse -> ResponseEntity.ok(loginResponse));
    }

    @PostMapping("/register")
    public Mono<ResponseEntity<RegisterResponse>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        return authService.registerUser(registerRequest)
                .map(registerResponse -> ResponseEntity.ok(registerResponse));
    }

    @GetMapping("/users/{userId}")
    public Mono<ResponseEntity<UserProfileResponse>> getUserProfile(@PathVariable String userId) {
        return authService.getUserProfile(userId).map(ResponseEntity::ok);
    }

}
