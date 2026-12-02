package com.dobby.domain.lease.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LeaseStatus {
    WAITING("상대방 연결 대기"),
    ACTIVE("계약 중"),
    ENDED("계약 종료");

    private final String description;
}
