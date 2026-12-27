package com.animelist.repository;

import com.animelist.model.AnimeHero;
import com.animelist.model.Hero;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface HeroRepository extends NamedEntityRepository<Hero> {
    record HeroTitle(Long heroId, String title) {
    }

    @Query("SELECT new com.animelist.repository.HeroRepository$HeroTitle(h.hero.id, MIN(a.title)) "
            + "FROM Anime a JOIN a.heroes h GROUP BY h.hero.id")
    List<HeroTitle> findTitles();

    record RoleInTitle(Long heroId, AnimeHero.HeroRole role) {
    }

    @Query("SELECT new com.animelist.repository.HeroRepository$RoleInTitle(h.hero.id, h.role) "
            + "FROM Anime a JOIN a.heroes h WHERE a.id = :animeId")
    List<RoleInTitle> findRoles(Long animeId);

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO animes_heroes (anime_id, role, hero_id)
            SELECT anime_id, role, :to FROM animes_heroes WHERE hero_id = :from
            ON CONFLICT DO NOTHING""")
    void copyWorks(Long from, Long to);

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = "DELETE FROM animes_heroes WHERE hero_id = :id")
    void deleteWorks(Long id);

    @Override
    @Query(nativeQuery = true,
            value = "SELECT EXISTS (SELECT 1 FROM animes_heroes WHERE hero_id = :id)")
    boolean hasWorks(Long id);
}
