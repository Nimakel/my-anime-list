package com.animelist.service;

import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeHero;
import com.animelist.model.Author;
import com.animelist.model.Hero;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface AnimeService {
    record UserContent(long ratings, long listEntries, long reviews, long comments) {
    }

    Anime add(Anime anime);

    Anime get(Long id);

    Anime update(Long id, Anime anime);

    /** Only administrators see a hidden title. Everything about it stays for its return. */
    void setHidden(Long id, boolean hidden);

    List<Anime> findHidden();

    boolean isHidden(Long id);

    /**
     * Deletes a hidden title with its ratings, reviews, comments and list entries.
     * A title that is not hidden can't be deleted.
     */
    void delete(Long id);

    UserContent countUserContent(Long id);

    List<Anime> findAllByStudioId(Long id);

    List<Anime> findAllByAuthorId(Long id);

    List<Anime> findAllByHeroId(Long id);

    /** Alphabetically, only visible titles with at least one visible hero. */
    List<Anime> findAllWithHeroes();

    List<Anime> findAllBySeriesId(Long id);

    /** Best matches first. Understands other spellings, for example "РеЗеро" for "Re:Zero". */
    List<Anime> search(String query);

    /** Titles by ID, for showing their names. */
    Map<Long, String> getNames(Collection<Long> ids);

    /** Links the person to these titles and only to them. */
    void setWorks(Author person, Map<AnimeAuthor.Job, List<Long>> works);

    /** Links the hero to these titles and only to them, in one role per title. */
    void setWorks(Hero hero, Map<AnimeHero.HeroRole, List<Long>> works);
}
