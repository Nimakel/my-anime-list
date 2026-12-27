package com.animelist.repository;

import com.animelist.model.Series;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface SeriesRepository extends JpaRepository<Series, Long> {
    Optional<Series> findFirstByNameIgnoreCaseOrderById(String name);
}
