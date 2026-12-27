package com.animelist.repository;

import com.animelist.model.Image;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ImageRepository extends JpaRepository<Image, Long> {
    @Query("SELECT i.source FROM Image i WHERE i.id = :id")
    Optional<String> findSource(Long id);

    /** Whether the picture belongs to a hidden record. */
    @Query(nativeQuery = true, value = """
            SELECT EXISTS (SELECT 1 FROM animes WHERE image_id = :id AND is_hidden)
                OR EXISTS (SELECT 1 FROM authors WHERE image_id = :id AND is_hidden)
                OR EXISTS (SELECT 1 FROM heroes WHERE image_id = :id AND is_hidden)
                OR EXISTS (SELECT 1 FROM studios WHERE image_id = :id AND is_hidden)""")
    boolean isOfHidden(Long id);
}
