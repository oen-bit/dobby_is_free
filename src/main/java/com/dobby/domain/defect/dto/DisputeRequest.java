package com.dobby.domain.defect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 이의 제기 사유 (필수) */
public record DisputeRequest(@NotBlank @Size(max = 500) String comment) {}
