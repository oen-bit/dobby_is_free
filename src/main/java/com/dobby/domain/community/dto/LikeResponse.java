package com.dobby.domain.community.dto;

public record LikeResponse(Long postId, boolean liked, long likeCount) {}
