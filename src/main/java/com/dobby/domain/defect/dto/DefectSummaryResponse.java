package com.dobby.domain.defect.dto;

/** 계약별 하자 기록 현황 (단계별 대시보드·퇴거 정산 화면용) */
public record DefectSummaryResponse(
        Long leaseId,
        long total,
        long pending,
        long agreed,
        long disputed,
        long waitingMyDecision
) {}
