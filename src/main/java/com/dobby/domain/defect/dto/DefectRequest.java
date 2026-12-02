package com.dobby.domain.defect.dto;

import com.dobby.domain.defect.entity.DefectPhase;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 하자 기록 등록·수정.
 * photoFileIds: /api/v1/files 로 먼저 업로드한 뒤 받은 fileId 목록 (본인 업로드만 가능)
 * takenAt: 사진 EXIF 촬영 시각 (없으면 생략)
 */
public record DefectRequest(
        @NotNull DefectPhase phase,
        @Size(max = 50) String area,
        @NotBlank @Size(max = 100) String title,
        @Size(max = 2000) String description,
        @PastOrPresent LocalDateTime takenAt,
        @Size(max = 10) List<@NotNull Long> photoFileIds
) {}
