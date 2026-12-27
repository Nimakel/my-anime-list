package com.animelist.service;

import com.animelist.dto.request.ReviewForm;
import com.animelist.dto.response.ReviewView;
import com.animelist.model.Review;
import java.util.List;
import java.util.Optional;

/**
 * A user writes at most one review of a title and can change it later.
 */
public interface ReviewService {
    int MAX_TITLE_LENGTH = 100;
    int MIN_LENGTH = 50;
    int MAX_LENGTH = 10000;

    /** Newest first. Hidden reviews are included only for administrators. */
    List<ReviewView> findAllByAnimeId(Long animeId, boolean withHidden);

    /** Newest first. */
    List<ReviewView> findAllByLogin(String login, boolean withHidden);

    Optional<Review> findOwn(String login, Long animeId);

    void save(String login, Long animeId, ReviewForm form);

    void deleteOwn(String login, Long animeId);

    /** Deletes anyone's review. */
    void delete(Long id);

    Review setHidden(Long id, boolean hidden);
}
