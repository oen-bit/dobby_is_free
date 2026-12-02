package com.dobby.domain.repair.dto;

import com.dobby.domain.repair.entity.RepairCategory;
import com.dobby.domain.repair.entity.RepairRequest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 수리업체가 보는 '주변 수리 요청' 목록 항목. 상세 주소는 포함하지 않는다. */
public record NearbyRepairRequestResponse(
        Long id,
        String title,
        String description,
        RepairCategory category,
        String categoryName,
        String regionName,
        double distanceKm,
        LocalDate preferredDate,
        Integer budgetMax,
        List<String> imageUrls,
        long bidCount,
        boolean alreadyBid,
        LocalDateTime createdAt
) {
    public static NearbyRepairRequestResponse of(RepairRequest r, double distanceKm,
                                                 long bidCount, boolean alreadyBid) {
        return new NearbyRepairRequestResponse(
                r.getId(),
                r.getTitle(),
                r.getDescription(),
                r.getCategory(),
                r.getCategory().getDescription(),
                r.getRegionName(),
                distanceKm,
                r.getPreferredDate(),
                r.getBudgetMax(),
                List.copyOf(r.getImageUrls()),
                bidCount,
                alreadyBid,
                r.getCreatedAt()
        );
    }
}
