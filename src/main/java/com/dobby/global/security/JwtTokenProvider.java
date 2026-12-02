package com.dobby.global.security;

import com.dobby.domain.user.BusinessSector;
import com.dobby.domain.user.UserType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Component
public class JwtTokenProvider {

    private static final String CLAIM_TYPE = "type";
    private static final String TYPE_ACCESS = "access";
    private static final String TYPE_REFRESH = "refresh";

    private final SecretKey secretKey;
    private final long accessTokenExpiration;
    private final long refreshTokenExpiration;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expiration}") long accessTokenExpiration,
            @Value("${jwt.refresh-token-expiration}") long refreshTokenExpiration
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpiration = accessTokenExpiration;
        this.refreshTokenExpiration = refreshTokenExpiration;
    }

    // Access Token 생성 (회원 ID, 이메일, 유형, 업종 클레임 포함)
    public String createAccessToken(Long userId, String email, UserType userType, BusinessSector businessSector) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiration);

        var builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_TYPE, TYPE_ACCESS)
                .claim("email", email)
                .claim("userType", userType.name())
                .issuedAt(now)
                .expiration(expiry);

        if (businessSector != null) {
            builder.claim("businessSector", businessSector.name());
        }

        return builder.signWith(secretKey).compact();
    }

    // Refresh Token 생성
    public String createRefreshToken(Long userId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + refreshTokenExpiration);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_TYPE, TYPE_REFRESH)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    public long getAccessTokenExpiration() {
        return accessTokenExpiration;
    }

    public long getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }

    /**
     * Access Token 검증 — 서명·만료뿐 아니라 type=access 인지도 확인한다.
     * (이전 코드는 Refresh Token 으로도 API 호출이 통과되는 문제가 있었음)
     */
    public boolean validateAccessToken(String token) {
        return parseValidClaims(token)
                .map(c -> TYPE_ACCESS.equals(c.get(CLAIM_TYPE, String.class)))
                .orElse(false);
    }

    /** Refresh Token 검증 후 회원 ID 반환. 유효하지 않으면 empty */
    public Optional<Long> getUserIdFromRefreshToken(String token) {
        return parseValidClaims(token)
                .filter(c -> TYPE_REFRESH.equals(c.get(CLAIM_TYPE, String.class)))
                .map(c -> Long.parseLong(c.getSubject()));
    }

    // 토큰에서 Spring Security 인증 객체 추출
    public Authentication getAuthentication(String token) {
        Claims claims = parseClaims(token);
        Long userId = Long.parseLong(claims.getSubject());
        String userType = claims.get("userType", String.class);
        String businessSector = claims.get("businessSector", String.class);

        List<GrantedAuthority> authorities = new ArrayList<>();
        if (userType != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + userType));
        }
        if (businessSector != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + businessSector));
        }

        return new UsernamePasswordAuthenticationToken(userId, null, authorities);
    }

    /** @deprecated 토큰 종류를 구분하지 않음. validateAccessToken 을 쓰세요. (기존 코드 호환용) */
    @Deprecated
    public boolean validateToken(String token) {
        return parseValidClaims(token).isPresent();
    }

    public Long getUserId(String token) {
        return Long.parseLong(parseClaims(token).getSubject());
    }

    private Optional<Claims> parseValidClaims(String token) {
        try {
            return Optional.of(parseClaims(token));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
