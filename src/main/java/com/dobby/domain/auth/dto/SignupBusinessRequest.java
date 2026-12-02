package com.dobby.domain.auth.dto;

import com.dobby.domain.user.BusinessSector;
import jakarta.validation.constraints.*;

/** 기업 회원가입 (일반 상가 / 수리·설비 업종) */
public record SignupBusinessRequest(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 8, max = 64)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "영문과 숫자를 모두 포함해야 합니다.")
        String password,
        @NotBlank @Size(max = 50) String name,
        @NotBlank
        @Pattern(regexp = "^0\\d{1,2}-?\\d{3,4}-?\\d{4}$", message = "전화번호 형식이 올바르지 않습니다.")
        String phone,
        @NotBlank
        @Pattern(regexp = "^\\d{3}-?\\d{2}-?\\d{5}$", message = "사업자등록번호는 10자리(000-00-00000)입니다.")
        String businessNumber,
        @NotBlank @Size(max = 100) String companyName,
        @NotNull BusinessSector businessSector
) {}
