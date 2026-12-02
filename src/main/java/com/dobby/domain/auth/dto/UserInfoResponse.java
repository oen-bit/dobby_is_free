package com.dobby.domain.auth.dto;

import com.dobby.domain.user.BusinessSector;
import com.dobby.domain.user.User;
import com.dobby.domain.user.UserType;

import java.time.LocalDateTime;

/** 로그인 응답·내 정보 조회에 쓰는 회원 정보 (비밀번호 등 민감 정보 제외) */
public record UserInfoResponse(
        Long id,
        String email,
        String name,
        String phone,
        UserType userType,
        String userTypeName,
        String companyName,
        BusinessSector businessSector,
        String businessSectorName,
        boolean serviceAreaRegistered,
        LocalDateTime createdAt
) {
    public static UserInfoResponse of(User u) {
        return new UserInfoResponse(
                u.getId(),
                u.getEmail(),
                u.getName(),
                u.getPhone(),
                u.getUserType(),
                u.getUserType().getDescription(),
                u.getCompanyName(),
                u.getBusinessSector(),
                u.getBusinessSector() != null ? u.getBusinessSector().getDescription() : null,
                u.hasServiceArea(),
                u.getCreatedAt()
        );
    }
}
