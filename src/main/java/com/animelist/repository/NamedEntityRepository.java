package com.animelist.repository;

import com.animelist.model.NamedEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;
import java.util.List;

@NoRepositoryBean
public interface NamedEntityRepository<T extends NamedEntity> extends JpaRepository<T, Long> {
    record TitleCount(Long id, long titles) {
    }

    void copyWorks(Long from, Long to);

    void deleteWorks(Long id);

    List<T> findAllByHiddenFalseOrderByNameAscIdAsc();

    List<T> findAllByHiddenTrueOrderByNameAscIdAsc();

    boolean existsByIdAndHiddenTrue(Long id);
}
