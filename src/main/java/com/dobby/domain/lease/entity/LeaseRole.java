package com.dobby.domain.lease.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 계약 안에서의 역할 */
@Getter
@RequiredArgsConstructor
public enum LeaseRole {
    LANDLORD("임대인"),
    TENANT("임차인");

    private final String description;
}
