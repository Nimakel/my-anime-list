package com.animelist.repository;

import com.animelist.model.AnimeAuthor;
import com.animelist.model.Author;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AuthorRepository extends NamedEntityRepository<Author> {
    record JobCount(Long authorId, AnimeAuthor.Job job, long works) {
    }

    @Query("SELECT new com.animelist.repository.AuthorRepository$JobCount("
            + "aa.author.id, aa.job, COUNT(a)) "
            + "FROM Anime a JOIN a.authors aa GROUP BY aa.author.id, aa.job")
    List<JobCount> countJobs();

    List<Author> findAllByMainJobIsNotNull();

    @Query("SELECT new com.animelist.repository.NamedEntityRepository$TitleCount("
            + "aa.author.id, COUNT(DISTINCT a)) FROM Anime a JOIN a.authors aa GROUP BY aa.author.id")
    List<TitleCount> countTitles();

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO animes_authors (anime_id, job, author_id)
            SELECT anime_id, job, :to FROM animes_authors WHERE author_id = :from
            ON CONFLICT DO NOTHING""")
    void copyWorks(Long from, Long to);

    @Override
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = "DELETE FROM animes_authors WHERE author_id = :id")
    void deleteWorks(Long id);

    @Override
    @Query(nativeQuery = true,
            value = "SELECT EXISTS (SELECT 1 FROM animes_authors WHERE author_id = :id)")
    boolean hasWorks(Long id);
}
