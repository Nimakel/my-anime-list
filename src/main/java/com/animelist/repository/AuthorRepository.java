package com.animelist.repository;

import com.animelist.model.Author;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface AuthorRepository extends JpaRepository<Author, Long> {
    Optional<Author> findFirstByNameIgnoreCaseOrderById(String name);
}
