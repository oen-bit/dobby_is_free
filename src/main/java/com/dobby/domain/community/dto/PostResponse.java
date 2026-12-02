package com.dobby.domain.community.dto;

import com.dobby.domain.community.entity.Post;
import com.dobby.domain.community.entity.PostCategory;

import java.time.LocalDateTime;
import java.util.List;

public record PostResponse(
        Long id,
        PostCategory category,
        String categoryName,
        String title,
        String content,
        List<String> imageUrls,
        Author author,
        boolean mine,
        boolean liked,
        long viewCount,
        long likeCount,
        long commentCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static PostResponse of(Post p, Long viewerId, boolean liked) {
        return new PostResponse(
                p.getId(),
                p.getCategory(),
                p.getCategory().getDescription(),
                p.getTitle(),
                p.getContent(),
                List.copyOf(p.getImageUrls()),
                Author.of(p.getAuthor()),
                p.isWrittenBy(viewerId),
                liked,
                p.getViewCount(),
                p.getLikeCount(),
                p.getCommentCount(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}
