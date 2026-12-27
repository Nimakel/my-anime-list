package com.animelist.service;

import com.animelist.dto.request.HeroForm;
import com.animelist.model.AnimeHero;
import com.animelist.model.Hero;
import java.util.Map;

public interface HeroService extends NamedEntityService<Hero, HeroForm> {
    /** One title for each hero, to tell namesakes apart. */
    Map<Long, String> getTitles();

    /** Roles of the heroes of one title. Empty when there is no such title. */
    Map<Long, AnimeHero.HeroRole> getRoles(Long animeId);
}
