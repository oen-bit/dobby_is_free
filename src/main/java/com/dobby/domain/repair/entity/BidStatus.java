package com.dobby.domain.repair.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BidStatus {
    PENDING("검토 대기"),
    ACCEPTED("채택"),
    REJECTED("미채택"),
    WITHDRAWN("업체가 철회");

    private final String description;
}
