package com.dobby.domain.community.dto;

import com.dobby.domain.community.entity.Post;
import com.dobby.domain.community.entity.PostCategory;

import java.time.LocalDateTime;

/** 게시글 목록 항목 (본문은 앞부분 100자만) */
public record PostSummaryResponse(
        Long id,
        PostCategory category,
        String categoryName,
        String title,
        String preview,
        String thumbnailUrl,
        Author author,
        long viewCount,
        long likeCount,
        long commentCount,
        LocalDateTime createdAt
) {
    public static PostSummaryResponse of(Post p) {
        String content = p.getContent();
        return new PostSummaryResponse(
                p.getId(),
                p.getCategory(),
                p.getCategory().getDescription(),
                p.getTitle(),
                content.length() > 100 ? content.substring(0, 100) + "…" : content,
                p.getImageUrls().isEmpty() ? null : p.getImageUrls().get(0),
                Author.of(p.getAuthor()),
                p.getViewCount(),
                p.getLikeCount(),
                p.getCommentCount(),
                p.getCreatedAt()
        );
    }
}
