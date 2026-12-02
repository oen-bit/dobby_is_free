package com.dobby.domain.auth.dto;

import jakarta.validation.constraints.*;

/** 개인(세입자)·집주인 회원가입 공용 */
public record SignupIndividualRequest(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 8, max = 64)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "영문과 숫자를 모두 포함해야 합니다.")
        String password,
        @NotBlank @Size(max = 50) String name,
        @Pattern(regexp = "^01[016789]-?\\d{3,4}-?\\d{4}$", message = "휴대폰 번호 형식이 올바르지 않습니다.")
        String phone
) {}
