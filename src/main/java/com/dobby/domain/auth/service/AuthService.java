package com.dobby.domain.auth.service;

import com.dobby.domain.auth.dto.*;
import com.dobby.domain.auth.entity.RefreshToken;
import com.dobby.domain.auth.repository.RefreshTokenRepository;
import com.dobby.domain.user.User;
import com.dobby.domain.user.UserRepository;
import com.dobby.domain.user.UserType;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import com.dobby.global.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    // ===== 회원가입 =====

    @Transactional
    public UserInfoResponse signupIndividual(SignupIndividualRequest req) {
        return signupPersonal(req, UserType.INDIVIDUAL);
    }

    /** 집주인 가입 — 입력 항목은 개인 회원과 같고 유형만 LANDLORD */
    @Transactional
    public UserInfoResponse signupLandlord(SignupIndividualRequest req) {
        return signupPersonal(req, UserType.LANDLORD);
    }

    private UserInfoResponse signupPersonal(SignupIndividualRequest req, UserType userType) {
        String email = normalizeEmail(req.email());
        validateEmail(email);

        User user = User.builder()
                .userType(userType)
                .email(email)
                .password(passwordEncoder.encode(req.password()))
                .name(req.name().trim())
                .phone(normalizeDigits(req.phone()))
                .build();
        return UserInfoResponse.of(userRepository.save(user));
    }

    @Transactional
    public UserInfoResponse signupBusiness(SignupBusinessRequest req) {
        String email = normalizeEmail(req.email());
        validateEmail(email);

        String businessNumber = normalizeDigits(req.businessNumber());
        if (userRepository.existsByBusinessNumber(businessNumber)) {
            throw new BusinessException(ErrorCode.BUSINESS_NUMBER_DUPLICATED);
        }

        User user = User.builder()
                .userType(UserType.BUSINESS)
                .email(email)
                .password(passwordEncoder.encode(req.password()))
                .name(req.name().trim())
                .phone(normalizeDigits(req.phone()))
                .businessNumber(businessNumber)
                .companyName(req.companyName().trim())
                .businessSector(req.businessSector())
                .build();
        return UserInfoResponse.of(userRepository.save(user));
    }

    // ===== 로그인 / 토큰 =====

    @Transactional
    public TokenResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(normalizeEmail(req.email()))
                .filter(u -> passwordEncoder.matches(req.password(), u.getPassword()))
                // 이메일이 없는지 비밀번호가 틀렸는지 구분하지 않음 (계정 존재 여부 노출 방지)
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_FAILED));
        return issueTokens(user);
    }

    /** Refresh Token 으로 Access Token 재발급 (Refresh Token 도 새로 교체) */
    @Transactional
    public TokenResponse refresh(RefreshRequest req) {
        Long userId = jwtTokenProvider.getUserIdFromRefreshToken(req.refreshToken())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        RefreshToken saved = refreshTokenRepository.findById(userId)
                .filter(t -> t.matches(req.refreshToken()))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        User user = userRepository.findById(saved.getUserId())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
        return issueTokens(user);
    }

    /** 로그아웃: 저장된 Refresh Token 삭제 (Access Token 은 만료(1시간)까지 유효) */
    @Transactional
    public void logout(Long userId) {
        refreshTokenRepository.deleteById(userId);
    }

    public UserInfoResponse me(Long userId) {
        return userRepository.findById(userId)
                .map(UserInfoResponse::of)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }

    // ===== 내부 =====

    private TokenResponse issueTokens(User user) {
        String accessToken = jwtTokenProvider.createAccessToken(
                user.getId(), user.getEmail(), user.getUserType(), user.getBusinessSector());
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getId());
        LocalDateTime expiresAt = LocalDateTime.now()
                .plusNanos(jwtTokenProvider.getRefreshTokenExpiration() * 1_000_000);

        refreshTokenRepository.findById(user.getId()).ifPresentOrElse(
                t -> t.rotate(refreshToken, expiresAt),
                () -> refreshTokenRepository.save(new RefreshToken(user.getId(), refreshToken, expiresAt))
        );

        return TokenResponse.of(accessToken, jwtTokenProvider.getAccessTokenExpiration(),
                refreshToken, UserInfoResponse.of(user));
    }

    private void validateEmail(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.EMAIL_DUPLICATED);
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    /** 하이픈 제거해서 숫자만 저장 (010-1234-5678 → 01012345678) */
    private static String normalizeDigits(String value) {
        return value == null || value.isBlank() ? null : value.replaceAll("\\D", "");
    }
}
