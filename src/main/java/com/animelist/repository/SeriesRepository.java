package com.animelist.repository;

import com.animelist.model.Series;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface SeriesRepository extends JpaRepository<Series, Long> {
    Optional<Series> findFirstByNameIgnoreCaseOrderById(String name);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM Series s WHERE NOT EXISTS (SELECT 1 FROM Anime a WHERE a.series = s)")
    void deleteEmpty();
}
