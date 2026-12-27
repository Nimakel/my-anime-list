package com.animelist.repository;

import com.animelist.model.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    @EntityGraph(attributePaths = "user")
    List<Comment> findAllByPersonIdOrderByCreatedAtDescIdDesc(Long personId);

    @EntityGraph(attributePaths = "user")
    List<Comment> findAllByAnimeIdOrderByCreatedAtDescIdDesc(Long animeId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Comment c SET c.person.id = :to WHERE c.person.id = :from")
    void movePersonComments(Long from, Long to);
}
