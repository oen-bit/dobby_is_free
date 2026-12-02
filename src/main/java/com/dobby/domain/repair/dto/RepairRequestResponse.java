package com.dobby.domain.repair.dto;

import com.dobby.domain.repair.entity.RepairCategory;
import com.dobby.domain.repair.entity.RepairRequest;
import com.dobby.domain.repair.entity.RepairRequestStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 수리 요청 상세.
 * 상세 주소·좌표는 요청자 본인과 채택된 업체에게만 채워지고, 그 외에는 null.
 */
public record RepairRequestResponse(
        Long id,
        String title,
        String description,
        RepairCategory category,
        String categoryName,
        String regionName,
        String addressDetail,
        Double latitude,
        Double longitude,
        LocalDate preferredDate,
        Integer budgetMax,
        List<String> imageUrls,
        RepairRequestStatus status,
        String statusName,
        Long acceptedBidId,
        long bidCount,
        Long defectId,
        LocalDateTime createdAt
) {
    public static RepairRequestResponse of(RepairRequest r, boolean revealAddress, long bidCount) {
        return new RepairRequestResponse(
                r.getId(),
                r.getTitle(),
                r.getDescription(),
                r.getCategory(),
                r.getCategory().getDescription(),
                r.getRegionName(),
                revealAddress ? r.getAddressDetail() : null,
                revealAddress ? r.getLatitude() : null,
                revealAddress ? r.getLongitude() : null,
                r.getPreferredDate(),
                r.getBudgetMax(),
                List.copyOf(r.getImageUrls()),
                r.getStatus(),
                r.getStatus().getDescription(),
                r.getAcceptedBidId(),
                bidCount,
                r.getDefectId(),
                r.getCreatedAt()
        );
    }
}
