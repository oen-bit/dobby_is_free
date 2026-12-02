package com.dobby.domain.defect.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DefectPhase {
    MOVE_IN("입주 시"),
    RESIDENCE("거주 중"),
    MOVE_OUT("퇴거 시");

    private final String description;
}
