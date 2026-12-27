package com.animelist.service;

import com.animelist.model.Illustrated;
import com.animelist.model.Image;
import java.io.Serializable;

public interface ImageService {
    int MAX_BYTES = 10 * 1024 * 1024;
    int MAX_SOURCE_LENGTH = 500;

    /** What can have a picture. Except for users, the names are parts of page addresses. */
    enum Subject {
        ANIME, PEOPLE, HEROES, STUDIOS, NEWS, USERS
    }

    /** A checked and reduced picture that is not saved yet. */
    record Picture(String contentType, byte[] data, String source) implements Serializable {
        public Picture withSource(String other) {
            return new Picture(contentType, data, other);
        }
    }

    Image get(Long id);

    /** Whether the picture belongs to a hidden title, person, character or studio. */
    boolean isOfHidden(Long id);

    /** Null when there is no picture or its source is unknown. */
    String getSource(Illustrated owner);

    /** Replaces the previous picture. Without a file only the source changes. */
    void save(Subject subject, Long id, byte[] file, String source);

    void save(Subject subject, Long id, Picture picture);

    /** Throws ImageException when the file is not a suitable picture. */
    Picture read(byte[] file, String source);

    /** Null for a blank source. Throws ImageException when it is too long. */
    String cleanSource(String source);

    void delete(Subject subject, Long id);
}
