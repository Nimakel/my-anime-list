package com.animelist.service;

import com.animelist.dto.request.AnimeForm;
import com.animelist.dto.request.CatalogueFilter;
import com.animelist.model.Anime;
import org.springframework.data.domain.Page;

public interface CatalogueService {
    Page<Anime> find(CatalogueFilter filter, int page);

    AnimeForm getForm(Long id);

    /** Creates a title when id is null. */
    Anime save(Long id, AnimeForm form);
}
