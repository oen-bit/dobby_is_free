package com.dobby.domain.community.repository;

import com.dobby.domain.community.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @Query("""
            select c from Comment c
            join fetch c.author
            where c.post.id = :postId and c.deleted = false
            order by c.id asc
            """)
    List<Comment> findByPostId(@Param("postId") Long postId);

    @Query("select c from Comment c join fetch c.post where c.id = :id and c.deleted = false")
    Optional<Comment> findActiveById(@Param("id") Long id);
}
