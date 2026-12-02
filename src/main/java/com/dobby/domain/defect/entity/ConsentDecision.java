package com.dobby.domain.defect.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConsentDecision {
    AGREE("동의"),
    DISPUTE("이의 제기");

    private final String description;
}
