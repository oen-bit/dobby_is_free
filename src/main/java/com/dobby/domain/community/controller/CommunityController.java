package com.dobby.domain.community.controller;

import com.dobby.domain.community.dto.*;
import com.dobby.domain.community.entity.PostCategory;
import com.dobby.domain.community.service.CommunityService;
import com.dobby.global.common.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 커뮤니티 게시판 (로그인한 모든 회원) */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CommunityController {

    private final CommunityService communityService;

    // ----- 게시글 -----

    /** 예: /posts?category=TIP&keyword=곰팡이&sort=popular&page=0&size=20 */
    @GetMapping("/posts")
    public PageResponse<PostSummaryResponse> list(@RequestParam(required = false) PostCategory category,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(defaultValue = "latest") String sort,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return communityService.search(category, keyword, sort, page, size);
    }

    @GetMapping("/posts/me")
    public PageResponse<PostSummaryResponse> myPosts(@AuthenticationPrincipal Long userId,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return communityService.getMyPosts(userId, page, size);
    }

    @GetMapping("/posts/{postId}")
    public PostResponse detail(@AuthenticationPrincipal Long userId, @PathVariable Long postId) {
        return communityService.getDetail(userId, postId);
    }

    @PostMapping("/posts")
    public ResponseEntity<PostResponse> create(@AuthenticationPrincipal Long userId,
                                               @Valid @RequestBody PostRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(communityService.create(userId, req));
    }

    @PutMapping("/posts/{postId}")
    public PostResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long postId,
                               @Valid @RequestBody PostRequest req) {
        return communityService.update(userId, postId, req);
    }

    @DeleteMapping("/posts/{postId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId, @PathVariable Long postId) {
        communityService.delete(userId, postId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/posts/{postId}/like")
    public LikeResponse like(@AuthenticationPrincipal Long userId, @PathVariable Long postId) {
        return communityService.toggleLike(userId, postId);
    }

    // ----- 댓글 -----

    @GetMapping("/posts/{postId}/comments")
    public List<CommentResponse> comments(@AuthenticationPrincipal Long userId, @PathVariable Long postId) {
        return communityService.getComments(userId, postId);
    }

    @PostMapping("/posts/{postId}/comments")
    public ResponseEntity<CommentResponse> addComment(@AuthenticationPrincipal Long userId,
                                                      @PathVariable Long postId,
                                                      @Valid @RequestBody CommentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(communityService.addComment(userId, postId, req));
    }

    @PutMapping("/comments/{commentId}")
    public CommentResponse updateComment(@AuthenticationPrincipal Long userId, @PathVariable Long commentId,
                                         @Valid @RequestBody CommentRequest req) {
        return communityService.updateComment(userId, commentId, req);
    }

    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@AuthenticationPrincipal Long userId, @PathVariable Long commentId) {
        communityService.deleteComment(userId, commentId);
        return ResponseEntity.noContent().build();
    }
}
