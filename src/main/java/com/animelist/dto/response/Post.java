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

    /** One of the three IDs is set: what the post is about. */
    Long getAnimeId();

    Long getPersonId();

    Long getHeroId();

    String getSubject();
}
