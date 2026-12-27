package com.animelist.dto.response;

import com.animelist.model.Review;
import java.time.Instant;

/**
 * A review or a comment in the list for administrators.
 */
public interface Post {
    String getKind();

    Long getId();

    String getLogin();

    /** Null for comments. */
    Review.ReviewType getType();

    /** Null for comments. */
    String getHeading();

    String getText();

    boolean isSpoiler();

    boolean isHidden();

    Instant getCreatedAt();

    /** Null when the comment is about a person. */
    Long getAnimeId();

    Long getPersonId();

    String getSubject();
}
