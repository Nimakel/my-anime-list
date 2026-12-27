package com.animelist.service;

import com.animelist.model.Anime;
import java.util.List;
import java.util.Optional;

public interface AnimeService {
    record UserContent(long ratings, long listEntries, long reviews, long comments) {
    }

    Anime add(Anime anime);

    Anime get(Long id);

    Anime update(Long id, Anime anime);

    /** Also deletes the ratings, reviews, comments and list entries of the title. */
    void delete(Long id);

    UserContent countUserContent(Long id);

    List<Anime> findAllByStudioId(Long id);

    List<Anime> findAllByAuthorId(Long id);

    List<Anime> findAllByHeroId(Long id);

    /** Alphabetically, only titles with at least one hero. */
    List<Anime> findAllWithHeroes();

    List<Anime> findAllBySeriesId(Long id);
}
