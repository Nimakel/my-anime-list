package com.animelist.service;

import com.animelist.dto.request.PersonForm;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Author;
import java.util.Map;

public interface AuthorService extends NamedEntityService<Author, PersonForm> {
    /**
     * The job chosen by an administrator, otherwise the most frequent one, by person ID.
     * People with neither are absent.
     */
    Map<Long, AnimeAuthor.Job> getMainJobs();

    /** In how many titles of the catalogue each one worked, by ID. Those without titles are absent. */
    Map<Long, Long> countTitles();
}
