package com.dobby.domain.community.dto;

import com.dobby.domain.community.entity.Comment;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        Long postId,
        String content,
        Author author,
        boolean mine,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static CommentResponse of(Comment c, Long viewerId) {
        return new CommentResponse(c.getId(), c.getPost().getId(), c.getContent(), Author.of(c.getAuthor()),
                c.isWrittenBy(viewerId), c.getCreatedAt(), c.getUpdatedAt());
    }
}
