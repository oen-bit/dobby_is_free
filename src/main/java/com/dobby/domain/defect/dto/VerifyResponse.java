package com.dobby.domain.defect.dto;

import java.time.LocalDateTime;

/** 동의 이후 내용·사진이 바뀌지 않았는지 검증 결과 */
public record VerifyResponse(
        Long defectId,
        boolean agreed,
        boolean intact,
        String currentHash,
        LocalDateTime agreedAt
) {}
