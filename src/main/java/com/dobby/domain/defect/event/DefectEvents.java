package com.dobby.domain.defect.event;

import com.dobby.domain.defect.entity.ConsentDecision;

/** 알림 연동용 이벤트 (@TransactionalEventListener 로 수신) */
public final class DefectEvents {

    private DefectEvents() {}

    /** 하자 기록 등록·수정 → 상대방에게 "확인 요청" 알림 */
    public record DefectRecorded(Long defectId, Long leaseId, Long counterpartId) {}

    /** 상대방이 동의/이의 → 작성자에게 알림 */
    public record DefectDecided(Long defectId, Long leaseId, Long reporterId, ConsentDecision decision) {}
}
