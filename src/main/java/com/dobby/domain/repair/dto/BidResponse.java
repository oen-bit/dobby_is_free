package com.dobby.domain.repair.dto;

import com.dobby.domain.repair.entity.BidStatus;
import com.dobby.domain.repair.entity.RepairBid;
import com.dobby.domain.repair.entity.RepairRequest;
import com.dobby.domain.user.User;
import com.dobby.global.util.GeoUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 세입자가 보는 견적 카드. 업체 전화번호는 채택된 견적에서만 공개. */
public record BidResponse(
        Long bidId,
        Long requestId,
        Long companyId,
        String companyName,
        String companyPhone,
        Double companyDistanceKm,
        Integer price,
        String message,
        Integer estimatedDays,
        LocalDate availableDate,
        BidStatus status,
        String statusName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static BidResponse of(RepairBid b) {
        User c = b.getCompany();
        RepairRequest r = b.getRequest();
        Double distance = c.hasServiceArea()
                ? GeoUtils.round1(GeoUtils.distanceKm(c.getServiceLatitude(), c.getServiceLongitude(),
                                                      r.getLatitude(), r.getLongitude()))
                : null;
        return new BidResponse(
                b.getId(),
                r.getId(),
                c.getId(),
                c.getDisplayName(),
                b.getStatus() == BidStatus.ACCEPTED ? c.getPhone() : null,
                distance,
                b.getPrice(),
                b.getMessage(),
                b.getEstimatedDays(),
                b.getAvailableDate(),
                b.getStatus(),
                b.getStatus().getDescription(),
                b.getCreatedAt(),
                b.getUpdatedAt()
        );
    }
}
