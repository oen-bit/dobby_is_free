package com.dobby.domain.repair.dto;

import com.dobby.domain.repair.entity.RepairCategory;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 세입자 수리 요청 등록.
 * latitude/longitude 는 프론트에서 주소 검색(카카오 지도 등)으로 변환해 보내준다.
 */
public record RepairRequestCreateRequest(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull RepairCategory category,
        @NotBlank @Size(max = 100) String regionName,
        @NotBlank @Size(max = 200) String addressDetail,
        @NotNull @DecimalMin("33.0") @DecimalMax("39.0") Double latitude,
        @NotNull @DecimalMin("124.0") @DecimalMax("132.0") Double longitude,
        @FutureOrPresent LocalDate preferredDate,
        @Positive Integer budgetMax,
        @Size(max = 10) List<@NotBlank @Size(max = 500) String> imageUrls,
        Long defectId
) {}
