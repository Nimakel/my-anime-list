package com.animelist.repository;

import com.animelist.model.Anime;
import com.animelist.service.AnimeService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AnimeRepository extends JpaRepository<Anime, Long>,
        JpaSpecificationExecutor<Anime> {
    @Query("SELECT new com.animelist.service.AnimeService$UserContent("
            + "(SELECT COUNT(r) FROM Rating r WHERE r.anime.id = :id), "
            + "(SELECT COUNT(o) FROM Order o WHERE o.anime.id = :id), "
            + "(SELECT COUNT(v) FROM Review v WHERE v.anime.id = :id), "
            + "(SELECT COUNT(c) FROM Comment c WHERE c.anime.id = :id)) "
            + "FROM Anime a WHERE a.id = :id")
    AnimeService.UserContent countUserContent(Long id);
    record ExternalId(Long animeId, String externalId) {
    }

    @Query("SELECT new com.animelist.repository.AnimeRepository$ExternalId(a.id, VALUE(e)) "
            + "FROM Anime a JOIN a.externalIds e WHERE KEY(e) = 'myanimelist'")
    List<ExternalId> findMyAnimeListIds();
    @Query("SELECT DISTINCT a FROM Anime a JOIN a.authors aa WHERE aa.author.id = :id")
    List<Anime> findAllByAuthorId(Long id);
    @Query("SELECT a FROM Anime a JOIN a.heroes h WHERE h.hero.id = :id")
    List<Anime> findAllByHeroId(Long id);
    @Query("SELECT DISTINCT a FROM Anime a JOIN a.heroes h "
            + "WHERE a.hidden = FALSE AND h.hero.hidden = FALSE ORDER BY a.title, a.id")
    List<Anime> findAllWithHeroes();

    List<Anime> findAllByHiddenTrueOrderByTitleAscIdAsc();

    boolean existsByIdAndHiddenTrue(Long id);
    @Query("SELECT a FROM Anime a JOIN a.studios ast WHERE ast.id = :id")
    List<Anime> findAllByStudioId(Long id);
    List<Anime> findAllBySeriesIdOrderBySeriesPosition(Long id);
}
