package com.dobby.domain.auth.controller;

import com.dobby.domain.auth.dto.*;
import com.dobby.domain.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ----- 로그인 없이 호출 (/api/v1/auth/** 는 permitAll) -----

    @PostMapping("/api/v1/auth/signup/individual")
    public ResponseEntity<UserInfoResponse> signupIndividual(@Valid @RequestBody SignupIndividualRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signupIndividual(req));
    }

    @PostMapping("/api/v1/auth/signup/landlord")
    public ResponseEntity<UserInfoResponse> signupLandlord(@Valid @RequestBody SignupIndividualRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signupLandlord(req));
    }

    @PostMapping("/api/v1/auth/signup/business")
    public ResponseEntity<UserInfoResponse> signupBusiness(@Valid @RequestBody SignupBusinessRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signupBusiness(req));
    }

    @PostMapping("/api/v1/auth/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/api/v1/auth/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return authService.refresh(req);
    }

    // ----- 로그인 필요 -----

    @PostMapping("/api/v1/users/me/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Long userId) {
        authService.logout(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/users/me")
    public UserInfoResponse me(@AuthenticationPrincipal Long userId) {
        return authService.me(userId);
    }
}
