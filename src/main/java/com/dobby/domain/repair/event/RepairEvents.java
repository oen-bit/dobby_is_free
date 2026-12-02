package com.dobby.domain.repair.event;

/**
 * 알림(Role 2 담당 알림/스케줄러)과 느슨하게 연결하기 위한 이벤트.
 * 알림 쪽에서 @TransactionalEventListener(phase = AFTER_COMMIT) 로 받아서 푸시/문자 등을 보내면 된다.
 */
public final class RepairEvents {

    private RepairEvents() {}

    /** 새 수리 요청 등록 → 반경 내 수리업체에게 알림 */
    public record RepairRequestCreated(Long requestId, double latitude, double longitude) {}

    /** 새 견적 도착 → 세입자에게 알림 */
    public record BidSubmitted(Long requestId, Long bidId, Long tenantId) {}

    /** 견적 채택 → 채택된 업체에게 알림 */
    public record BidAccepted(Long requestId, Long bidId, Long companyId) {}

    /** 새 메시지 → 상대방에게 알림 */
    public record MessageSent(Long bidId, Long receiverId) {}
}
