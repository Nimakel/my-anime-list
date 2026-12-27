package com.animelist.service;

import com.animelist.dto.request.HeroForm;
import com.animelist.model.Hero;
import java.util.Map;

public interface HeroService extends NamedEntityService<Hero, HeroForm> {
    /** One title for each hero, to tell namesakes apart. */
    Map<Long, String> getTitles();
}
