package com.animelist.repository;

import com.animelist.model.Review;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    @EntityGraph(attributePaths = {"user", "anime"})
    List<Review> findAllByAnimeIdOrderByCreatedAtDescIdDesc(Long animeId);

    @EntityGraph(attributePaths = {"user", "anime"})
    List<Review> findAllByUserLoginOrderByCreatedAtDescIdDesc(String login);

    Optional<Review> findByUserLoginAndAnimeId(String login, Long animeId);
}
