package com.dobby.domain.repair.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** 견적 제출·수정 */
public record BidRequest(
        @NotNull @Positive @Max(100_000_000) Integer price,
        @Size(max = 1000) String message,
        @Positive @Max(365) Integer estimatedDays,
        @FutureOrPresent LocalDate availableDate
) {}
