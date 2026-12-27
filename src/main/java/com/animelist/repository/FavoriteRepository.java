package com.animelist.repository;

import com.animelist.model.Favorite;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    @EntityGraph(attributePaths = {"anime", "person", "hero"})
    List<Favorite> findAllByUserLoginOrderByCreatedAtDescIdDesc(String login);

    Optional<Favorite> findByUserLoginAndAnimeId(String login, Long animeId);

    Optional<Favorite> findByUserLoginAndPersonId(String login, Long personId);

    Optional<Favorite> findByUserLoginAndHeroId(String login, Long heroId);

    /** Rows left with the old person disappear together with that person. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO favorites (user_id, author_id, created_at)
            SELECT user_id, :to, created_at FROM favorites WHERE author_id = :from
            ON CONFLICT DO NOTHING""")
    void copyPersonFavorites(Long from, Long to);

    /** Rows left with the old hero disappear together with that hero. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO favorites (user_id, hero_id, created_at)
            SELECT user_id, :to, created_at FROM favorites WHERE hero_id = :from
            ON CONFLICT DO NOTHING""")
    void copyHeroFavorites(Long from, Long to);
}
