package com.dobby.domain.repair.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RepairRequestStatus {
    OPEN("견적 받는 중"),
    MATCHED("업체 선정 완료"),
    IN_PROGRESS("수리 중"),
    COMPLETED("수리 완료"),
    CANCELLED("요청 취소");

    private final String description;
}
