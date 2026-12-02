package com.dobby.domain.defect.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DefectStatus {
    PENDING("상대방 확인 대기"),
    AGREED("양측 동의 완료"),
    DISPUTED("이의 제기됨");

    private final String description;
}
