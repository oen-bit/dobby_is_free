package com.dobby.domain.user;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BusinessSector {
    GENERAL("일반 상가"),
    REPAIR("수리·설비 업종");

    private final String description;
}