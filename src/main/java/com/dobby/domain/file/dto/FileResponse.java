package com.dobby.domain.file.dto;

import com.dobby.domain.file.entity.StoredFile;

import java.time.LocalDateTime;

public record FileResponse(
        Long fileId,
        String url,
        String originalName,
        String contentType,
        long size,
        String sha256,
        LocalDateTime uploadedAt
) {
    public static FileResponse of(StoredFile f) {
        return new FileResponse(f.getId(), f.getUrl(), f.getOriginalName(), f.getContentType(),
                f.getSize(), f.getSha256(), f.getCreatedAt());
    }
}
