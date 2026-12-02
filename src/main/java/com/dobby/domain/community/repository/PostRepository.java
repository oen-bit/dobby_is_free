package com.dobby.domain.community.repository;

import com.dobby.domain.community.entity.Post;
import com.dobby.domain.community.entity.PostCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    @Query(value = """
            select p from Post p
            join fetch p.author
            where p.deleted = false
              and (:category is null or p.category = :category)
              and (:keyword is null or p.title like concat('%', :keyword, '%')
                                    or p.content like concat('%', :keyword, '%'))
            """,
            countQuery = """
            select count(p) from Post p
            where p.deleted = false
              and (:category is null or p.category = :category)
              and (:keyword is null or p.title like concat('%', :keyword, '%')
                                    or p.content like concat('%', :keyword, '%'))
            """)
    Page<Post> search(@Param("category") PostCategory category,
                      @Param("keyword") String keyword,
                      Pageable pageable);

    @Query(value = "select p from Post p join fetch p.author where p.deleted = false and p.author.id = :authorId",
            countQuery = "select count(p) from Post p where p.deleted = false and p.author.id = :authorId")
    Page<Post> findByAuthor(@Param("authorId") Long authorId, Pageable pageable);

    @Query("select p from Post p join fetch p.author where p.id = :id and p.deleted = false")
    Optional<Post> findActiveById(@Param("id") Long id);

    // ----- 카운터: 동시 요청에도 정확하도록 DB 에서 바로 증감 -----

    @Modifying
    @Query("update Post p set p.viewCount = p.viewCount + 1 where p.id = :id and p.deleted = false")
    int increaseViewCount(@Param("id") Long id);

    @Modifying
    @Query("update Post p set p.likeCount = p.likeCount + :delta where p.id = :id")
    void addLikeCount(@Param("id") Long id, @Param("delta") long delta);

    @Modifying
    @Query("update Post p set p.commentCount = p.commentCount + :delta where p.id = :id")
    void addCommentCount(@Param("id") Long id, @Param("delta") long delta);
}
