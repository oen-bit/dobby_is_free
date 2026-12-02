package com.dobby.domain.community.dto;

import com.dobby.domain.community.entity.PostCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** imageUrls: /api/v1/files 업로드 응답의 url */
public record PostRequest(
        @NotNull PostCategory category,
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 5000) String content,
        @Size(max = 10) List<@NotBlank @Size(max = 500) String> imageUrls
) {}
