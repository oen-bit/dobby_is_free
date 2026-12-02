package com.dobby.domain.lease.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** 계약 등록·수정 */
public record LeaseRequest(
        @NotBlank @Size(max = 100) String houseName,
        @NotBlank @Size(max = 200) String address,
        @Size(max = 100) String addressDetail,
        @PositiveOrZero Long deposit,
        @PositiveOrZero Integer monthlyRent,
        @PositiveOrZero Integer maintenanceFee,
        @Min(1) @Max(31) Integer rentDueDay,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate
) {}
