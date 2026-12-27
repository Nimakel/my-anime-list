package com.animelist.repository;

import com.animelist.dto.response.RatingSummary;
import com.animelist.model.Rating;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RatingRepository extends JpaRepository<Rating, Long> {
    @EntityGraph(attributePaths = {"anime", "anime.series"})
    List<Rating> findAllByUserIdOrderByUpdatedAtDescIdDesc(Long userId);

    List<Rating> findAllByAnimeIdAndUserIdIn(Long animeId, Collection<Long> userIds);

    List<Rating> findAllByUserLoginAndAnimeIdIn(String login, Collection<Long> animeIds);

    Optional<Rating> findByUserLoginAndAnimeId(String login, Long animeId);

    @Query("SELECT new com.animelist.dto.response.RatingSummary(AVG(r.score), COUNT(r)) "
            + "FROM Rating r WHERE r.anime.id = :animeId")
    RatingSummary getSummary(Long animeId);
}
