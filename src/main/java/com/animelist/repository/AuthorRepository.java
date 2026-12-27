package com.animelist.repository;

import com.animelist.model.Author;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface AuthorRepository extends NamedEntityRepository<Author> {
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
