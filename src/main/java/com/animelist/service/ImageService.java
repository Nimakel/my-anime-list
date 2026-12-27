package com.animelist.service;

import com.animelist.model.Illustrated;
import com.animelist.model.Image;

public interface ImageService {
    int MAX_BYTES = 10 * 1024 * 1024;
    int MAX_SOURCE_LENGTH = 500;

    /** What can have a picture. Except for users, the names are parts of page addresses. */
    enum Subject {
        ANIME, PEOPLE, HEROES, STUDIOS, NEWS, USERS
    }

    Image get(Long id);

    /** Whether the picture belongs to a hidden title, person, character or studio. */
    boolean isOfHidden(Long id);

    /** Null when there is no picture or its source is unknown. */
    String getSource(Illustrated owner);

    /** Replaces the previous picture. Without a file only the source changes. */
    void save(Subject subject, Long id, byte[] file, String source);

    void delete(Subject subject, Long id);
}
