package com.animelist.service;

import com.animelist.dto.request.NameForm;
import com.animelist.model.Studio;
import java.util.Map;

public interface StudioService extends NamedEntityService<Studio, NameForm> {
    /** In how many titles of the catalogue each one worked, by ID. Those without titles are absent. */
    Map<Long, Long> countTitles();
}
