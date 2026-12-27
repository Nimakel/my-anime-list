package com.animelist.service;

import com.animelist.model.Comment;
import java.util.List;

public interface CommentService {
    int MAX_LENGTH = 2000;

    /** Newest first. Hidden comments are included only for administrators. */
    List<Comment> findAllByPersonId(Long personId, boolean withHidden);

    /** Newest first. Hidden comments are included only for administrators. */
    List<Comment> findAllByHeroId(Long heroId, boolean withHidden);

    /** Newest first. Hidden comments are included only for administrators. */
    List<Comment> findAllByAnimeId(Long animeId, boolean withHidden);

    Comment addToPerson(Long personId, String login, String text, boolean spoiler);

    Comment addToHero(Long heroId, String login, String text, boolean spoiler);

    Comment addToTitle(Long animeId, String login, String text, boolean spoiler);

    /** Deletes the user's own comment and returns it. */
    Comment deleteOwn(Long id, String login);

    /** Deletes anyone's comment. */
    Comment delete(Long id);

    Comment setHidden(Long id, boolean hidden);
}
