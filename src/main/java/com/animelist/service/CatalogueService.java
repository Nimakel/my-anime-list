package com.animelist.service;

import com.animelist.dto.request.AnimeForm;
import com.animelist.dto.request.CatalogueFilter;
import com.animelist.dto.request.RandomFilter;
import com.animelist.model.Anime;
import org.springframework.data.domain.Page;
import java.util.List;
import java.util.Optional;

public interface CatalogueService {
    Page<Anime> find(CatalogueFilter filter, int page);

    /** Visible titles that are coming out now, new ones first. */
    List<Anime> findAiring(int limit);

    /** Empty when nothing matches. */
    Optional<Anime> findRandom(RandomFilter filter);

    AnimeForm getForm(Long id);

    /** Creates a title when id is null. */
    Anime save(Long id, AnimeForm form);
}
