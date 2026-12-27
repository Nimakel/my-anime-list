package com.animelist.repository;

import com.animelist.dto.response.AverageScore;
import com.animelist.dto.response.RatingSummary;
import com.animelist.dto.response.TopEntry;
import com.animelist.model.Rating;
import org.springframework.data.domain.Limit;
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

    @Query("SELECT new com.animelist.dto.response.AverageScore(r.anime.id, AVG(r.score)) "
            + "FROM Rating r WHERE r.anime.id IN :animeIds GROUP BY r.anime.id")
    List<AverageScore> findAverages(Collection<Long> animeIds);

    /**
     * Every title gets extraVotes imaginary votes equal to the average of the whole site,
     * so a single high score doesn't beat many good ones. Hidden titles don't count.
     */
    @Query("SELECT new com.animelist.dto.response.TopEntry(a, AVG(r.score), COUNT(r), "
            + "(SUM(r.score) + :extraVotes * "
            + "(SELECT AVG(x.score) FROM Rating x WHERE x.anime.hidden = FALSE)) "
            + "/ (COUNT(r) + :extraVotes)) "
            + "FROM Rating r JOIN r.anime a WHERE a.hidden = FALSE GROUP BY a "
            + "ORDER BY (SUM(r.score) + :extraVotes * "
            + "(SELECT AVG(x.score) FROM Rating x WHERE x.anime.hidden = FALSE)) "
            + "/ (COUNT(r) + :extraVotes) DESC, COUNT(r) DESC, a.title, a.id")
    List<TopEntry> findTop(double extraVotes, Limit limit);
}
