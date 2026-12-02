package com.dobby.domain.community.service;

import com.dobby.domain.community.dto.*;
import com.dobby.domain.community.entity.Comment;
import com.dobby.domain.community.entity.Post;
import com.dobby.domain.community.entity.PostCategory;
import com.dobby.domain.community.entity.PostLike;
import com.dobby.domain.community.repository.CommentRepository;
import com.dobby.domain.community.repository.PostLikeRepository;
import com.dobby.domain.community.repository.PostRepository;
import com.dobby.domain.user.User;
import com.dobby.domain.user.UserRepository;
import com.dobby.global.common.PageResponse;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommunityService {

    private static final int MAX_PAGE_SIZE = 50;

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository likeRepository;
    private final UserRepository userRepository;

    // ===== 게시글 =====

    /** sort: latest(기본) | popular(좋아요순) | views(조회순) */
    public PageResponse<PostSummaryResponse> search(PostCategory category, String keyword,
                                                    String sort, int page, int size) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return PageResponse.of(postRepository.search(category, kw, pageable(sort, page, size)),
                PostSummaryResponse::of);
    }

    public PageResponse<PostSummaryResponse> getMyPosts(Long userId, int page, int size) {
        return PageResponse.of(postRepository.findByAuthor(userId, pageable("latest", page, size)),
                PostSummaryResponse::of);
    }

    /** 상세 조회 (조회수 +1) */
    @Transactional
    public PostResponse getDetail(Long userId, Long postId) {
        // 엔티티를 읽기 전에 증가시켜야 응답에 최신 조회수가 담김
        if (postRepository.increaseViewCount(postId) == 0) throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        Post post = findPost(postId);
        return PostResponse.of(post, userId, likeRepository.existsByPostIdAndUserId(postId, userId));
    }

    @Transactional
    public PostResponse create(Long userId, PostRequest req) {
        Post post = postRepository.save(Post.builder()
                .author(getUser(userId))
                .category(req.category())
                .title(req.title())
                .content(req.content())
                .imageUrls(req.imageUrls())
                .build());
        return PostResponse.of(post, userId, false);
    }

    @Transactional
    public PostResponse update(Long userId, Long postId, PostRequest req) {
        Post post = findOwnPost(userId, postId);
        post.update(req.category(), req.title(), req.content(), req.imageUrls());
        return PostResponse.of(post, userId, likeRepository.existsByPostIdAndUserId(postId, userId));
    }

    @Transactional
    public void delete(Long userId, Long postId) {
        findOwnPost(userId, postId).delete();
    }

    /** 좋아요 토글 */
    @Transactional
    public LikeResponse toggleLike(Long userId, Long postId) {
        Post post = findPost(postId);
        Optional<PostLike> existing = likeRepository.findByPostIdAndUserId(postId, userId);
        boolean liked;
        if (existing.isPresent()) {
            likeRepository.delete(existing.get());
            postRepository.addLikeCount(postId, -1);
            liked = false;
        } else {
            likeRepository.save(new PostLike(post, getUser(userId)));
            postRepository.addLikeCount(postId, 1);
            liked = true;
        }
        long count = Math.max(0, post.getLikeCount() + (liked ? 1 : -1));
        return new LikeResponse(postId, liked, count);
    }

    // ===== 댓글 =====

    public List<CommentResponse> getComments(Long userId, Long postId) {
        findPost(postId);
        return commentRepository.findByPostId(postId).stream()
                .map(c -> CommentResponse.of(c, userId))
                .toList();
    }

    @Transactional
    public CommentResponse addComment(Long userId, Long postId, CommentRequest req) {
        Post post = findPost(postId);
        Comment comment = commentRepository.save(new Comment(post, getUser(userId), req.content()));
        postRepository.addCommentCount(postId, 1);
        return CommentResponse.of(comment, userId);
    }

    @Transactional
    public CommentResponse updateComment(Long userId, Long commentId, CommentRequest req) {
        Comment comment = findOwnComment(userId, commentId);
        comment.update(req.content());
        return CommentResponse.of(comment, userId);
    }

    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        Comment comment = findOwnComment(userId, commentId);
        comment.delete();
        postRepository.addCommentCount(comment.getPost().getId(), -1);
    }

    // ===== 내부 =====

    private Pageable pageable(String sort, int page, int size) {
        Sort order = switch (sort == null ? "latest" : sort) {
            case "popular" -> Sort.by(Sort.Order.desc("likeCount"), Sort.Order.desc("id"));
            case "views" -> Sort.by(Sort.Order.desc("viewCount"), Sort.Order.desc("id"));
            default -> Sort.by(Sort.Order.desc("id"));
        };
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), order);
    }

    private Post findPost(Long postId) {
        return postRepository.findActiveById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
    }

    private Post findOwnPost(Long userId, Long postId) {
        Post post = findPost(postId);
        if (!post.isWrittenBy(userId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        return post;
    }

    private Comment findOwnComment(Long userId, Long commentId) {
        Comment comment = commentRepository.findActiveById(commentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));
        if (!comment.isWrittenBy(userId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        return comment;
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }
}
