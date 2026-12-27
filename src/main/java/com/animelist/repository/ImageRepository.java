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
}
