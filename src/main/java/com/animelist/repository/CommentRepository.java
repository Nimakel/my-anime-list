package com.animelist.repository;

import com.animelist.dto.response.Post;
import com.animelist.model.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    @EntityGraph(attributePaths = "user")
    List<Comment> findAllByPersonIdOrderByCreatedAtDescIdDesc(Long personId);

    @EntityGraph(attributePaths = "user")
    List<Comment> findAllByHeroIdOrderByCreatedAtDescIdDesc(Long heroId);

    @EntityGraph(attributePaths = "user")
    List<Comment> findAllByAnimeIdOrderByCreatedAtDescIdDesc(Long animeId);

    /** Reviews and comments together, newest first. */
    @Query(nativeQuery = true, value = """
            SELECT * FROM (
                SELECT 'REVIEW' AS kind, r.id, u.login, r.type, r.title AS heading, r.text,
                       r.spoiler, r.hidden, r.created_at AS "createdAt",
                       r.anime_id AS "animeId", NULL::BIGINT AS "personId",
                       NULL::BIGINT AS "heroId", a.title AS subject
                FROM reviews r JOIN users u ON u.id = r.user_id JOIN animes a ON a.id = r.anime_id
                UNION ALL
                SELECT 'COMMENT', c.id, u.login, NULL, NULL, c.text,
                       c.spoiler, c.hidden, c.created_at,
                       c.anime_id, c.author_id, c.hero_id, COALESCE(a.title, p.name, h.name)
                FROM comments c JOIN users u ON u.id = c.user_id
                    LEFT JOIN animes a ON a.id = c.anime_id
                    LEFT JOIN authors p ON p.id = c.author_id
                    LEFT JOIN heroes h ON h.id = c.hero_id
            ) posts
            WHERE (:kind = '' OR kind = :kind) AND (NOT :hidden OR hidden)
                AND STRPOS(LOWER(CONCAT_WS(' ', login, heading, text, subject)), LOWER(:q)) > 0
            ORDER BY "createdAt" DESC, kind, id DESC""", countQuery = """
            SELECT COUNT(*) FROM (
                SELECT 'REVIEW' AS kind, r.hidden,
                       CONCAT_WS(' ', u.login, r.title, r.text, a.title) AS words
                FROM reviews r JOIN users u ON u.id = r.user_id JOIN animes a ON a.id = r.anime_id
                UNION ALL
                SELECT 'COMMENT', c.hidden,
                       CONCAT_WS(' ', u.login, c.text, COALESCE(a.title, p.name, h.name))
                FROM comments c JOIN users u ON u.id = c.user_id
                    LEFT JOIN animes a ON a.id = c.anime_id
                    LEFT JOIN authors p ON p.id = c.author_id
                    LEFT JOIN heroes h ON h.id = c.hero_id
            ) posts
            WHERE (:kind = '' OR kind = :kind) AND (NOT :hidden OR hidden)
                AND STRPOS(LOWER(words), LOWER(:q)) > 0""")
    Page<Post> findPosts(String kind, boolean hidden, String q, Pageable page);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Comment c SET c.person.id = :to WHERE c.person.id = :from")
    void movePersonComments(Long from, Long to);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Comment c SET c.hero.id = :to WHERE c.hero.id = :from")
    void moveHeroComments(Long from, Long to);
}
