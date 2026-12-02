package com.dobby.domain.repair.dto;

import jakarta.validation.constraints.*;

/** 수리업체 활동 지역 등록: 사업장 위치 + 출장 가능 반경 */
public record ServiceAreaRequest(
        @NotBlank @Size(max = 200) String address,
        @NotNull @DecimalMin("33.0") @DecimalMax("39.0") Double latitude,
        @NotNull @DecimalMin("124.0") @DecimalMax("132.0") Double longitude,
        @NotNull @Min(1) @Max(30) Integer radiusKm
) {}
