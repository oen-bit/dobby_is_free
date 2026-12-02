package com.dobby.domain.repair.dto;

import com.dobby.domain.repair.entity.BidStatus;
import com.dobby.domain.repair.entity.RepairBid;
import com.dobby.domain.repair.entity.RepairRequest;
import com.dobby.domain.repair.entity.RepairRequestStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 업체가 보는 '내 견적' 목록.
 * 채택되면 상세 주소와 세입자 연락처가 공개된다.
 */
public record MyBidResponse(
        Long bidId,
        Long requestId,
        String requestTitle,
        String regionName,
        RepairRequestStatus requestStatus,
        String requestStatusName,
        Integer price,
        String message,
        Integer estimatedDays,
        LocalDate availableDate,
        BidStatus status,
        String statusName,
        String addressDetail,
        String tenantName,
        String tenantPhone,
        LocalDateTime createdAt
) {
    public static MyBidResponse of(RepairBid b) {
        RepairRequest r = b.getRequest();
        boolean accepted = b.getStatus() == BidStatus.ACCEPTED;
        return new MyBidResponse(
                b.getId(),
                r.getId(),
                r.getTitle(),
                r.getRegionName(),
                r.getStatus(),
                r.getStatus().getDescription(),
                b.getPrice(),
                b.getMessage(),
                b.getEstimatedDays(),
                b.getAvailableDate(),
                b.getStatus(),
                b.getStatus().getDescription(),
                accepted ? r.getAddressDetail() : null,
                accepted ? r.getRequester().getName() : null,
                accepted ? r.getRequester().getPhone() : null,
                b.getCreatedAt()
        );
    }
}
