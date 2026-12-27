package com.animelist.repository;

import com.animelist.model.Studio;
import org.springframework.data.jpa.repository.Modifying;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface StudioRepository extends NamedEntityRepository<Studio> {
    @Query("SELECT new com.animelist.repository.NamedEntityRepository$TitleCount("
            + "s.id, COUNT(DISTINCT a)) FROM Anime a JOIN a.studios s GROUP BY s.id")
    List<TitleCount> countTitles();

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO animes_studios (anime_id, studio_id)
            SELECT anime_id, :to FROM animes_studios WHERE studio_id = :from
            ON CONFLICT DO NOTHING""")
    void copyWorks(Long from, Long to);

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = "DELETE FROM animes_studios WHERE studio_id = :id")
    void deleteWorks(Long id);

    @Override
    @Query(nativeQuery = true,
            value = "SELECT EXISTS (SELECT 1 FROM animes_studios WHERE studio_id = :id)")
    boolean hasWorks(Long id);
}
