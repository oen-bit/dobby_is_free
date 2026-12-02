package com.dobby.domain.auth.dto;

public record TokenResponse(
        String grantType,
        String accessToken,
        long accessTokenExpiresIn,   // 밀리초
        String refreshToken,
        UserInfoResponse user
) {
    public static TokenResponse of(String accessToken, long expiresIn, String refreshToken, UserInfoResponse user) {
        return new TokenResponse("Bearer", accessToken, expiresIn, refreshToken, user);
    }
}
