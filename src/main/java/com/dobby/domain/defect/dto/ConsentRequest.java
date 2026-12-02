package com.dobby.domain.defect.dto;

import jakarta.validation.constraints.Size;

/** 동의 시 남길 메모 (선택) */
public record ConsentRequest(@Size(max = 500) String comment) {}
