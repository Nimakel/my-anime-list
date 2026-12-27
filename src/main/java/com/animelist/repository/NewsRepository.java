package com.animelist.repository;

import com.animelist.model.News;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface NewsRepository extends JpaRepository<News, Long> {
    /** Drafts first, then the newest. Null for a person or a studio means any. */
    @Query("SELECT n FROM News n WHERE (:drafts = TRUE OR n.publishedAt IS NOT NULL) "
            + "AND (:person IS NULL OR EXISTS "
            + "(SELECT 1 FROM n.people p WHERE p.id = :person)) "
            + "AND (:studio IS NULL OR EXISTS "
            + "(SELECT 1 FROM n.studios s WHERE s.id = :studio)) "
            + "ORDER BY n.publishedAt DESC NULLS FIRST, n.id DESC")
    Page<News> find(boolean drafts, Long person, Long studio, Pageable page);

    boolean existsByStudiosIdAndPublishedAtIsNotNull(Long studioId);

    /** Links left with the old record disappear together with it. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO news_people (news_id, author_id)
            SELECT news_id, :to FROM news_people WHERE author_id = :from
            ON CONFLICT DO NOTHING""")
    void copyPersonNews(Long from, Long to);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            INSERT INTO news_studios (news_id, studio_id)
            SELECT news_id, :to FROM news_studios WHERE studio_id = :from
            ON CONFLICT DO NOTHING""")
    void copyStudioNews(Long from, Long to);
}
