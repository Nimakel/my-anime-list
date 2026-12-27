package com.animelist.service.impl;

import com.animelist.dto.request.ReviewForm;
import com.animelist.dto.response.ReviewView;
import com.animelist.exception.NotFoundException;
import com.animelist.exception.ReviewException;
import com.animelist.model.Anime;
import com.animelist.model.Rating;
import com.animelist.model.Review;
import com.animelist.model.User;
import com.animelist.repository.RatingRepository;
import com.animelist.repository.ReviewRepository;
import com.animelist.repository.UserRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.ReviewService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class ReviewServiceImpl implements ReviewService {
    private final ReviewRepository reviewRepository;
    private final RatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final AnimeService animeService;

    @Override
    @Transactional(readOnly = true)
    public List<ReviewView> findAllByAnimeId(Long animeId, boolean withHidden) {
        List<Review> reviews = visible(
                reviewRepository.findAllByAnimeIdOrderByCreatedAtDescIdDesc(animeId), withHidden);
        Map<Long, Integer> scores = ratingRepository.findAllByAnimeIdAndUserIdIn(animeId,
                        reviews.stream().map(review -> review.getUser().getId()).toList()).stream()
                .collect(Collectors.toMap(rating -> rating.getUser().getId(), Rating::getScore));
        return reviews.stream()
                .map(review -> new ReviewView(review, scores.get(review.getUser().getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewView> findAllByLogin(String login, boolean withHidden) {
        List<Review> reviews = visible(
                reviewRepository.findAllByUserLoginOrderByCreatedAtDescIdDesc(login), withHidden)
                .stream().filter(review -> !review.getAnime().isHidden()).toList();
        Map<Long, Integer> scores = ratingRepository.findAllByUserLoginAndAnimeIdIn(login,
                        reviews.stream().map(review -> review.getAnime().getId()).toList()).stream()
                .collect(Collectors.toMap(rating -> rating.getAnime().getId(), Rating::getScore));
        return reviews.stream()
                .map(review -> new ReviewView(review, scores.get(review.getAnime().getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Review> findOwn(String login, Long animeId) {
        return reviewRepository.findByUserLoginAndAnimeId(login, animeId);
    }

    @Override
    public void save(String login, Long animeId, ReviewForm form) {
        // Two quick clicks must not create two reviews.
        User user = userRepository.findByLoginForUpdate(login).orElseThrow(() ->
                new NotFoundException("No user with login: " + login));
        Anime anime = animeService.get(animeId);
        Review review = reviewRepository.findByUserLoginAndAnimeId(login, animeId)
                .orElseGet(Review::new);
        if (review.getId() == null && !anime.isOut()) {
            throw new ReviewException("Рецензию можно написать после выхода первой серии.");
        }
        String title = clean(form.getTitle());
        String text = clean(form.getText());
        if (form.getType() == null) {
            throw new ReviewException("Выберите тип рецензии.");
        }
        if (title.isEmpty() || title.length() > MAX_TITLE_LENGTH) {
            throw new ReviewException("Заголовок: от 1 до " + MAX_TITLE_LENGTH + " символов.");
        }
        if (text.length() < MIN_LENGTH || text.length() > MAX_LENGTH) {
            throw new ReviewException("Текст: от " + MIN_LENGTH + " до " + MAX_LENGTH
                    + " символов, сейчас " + text.length() + ".");
        }
        review.setUser(user);
        review.setAnime(anime);
        review.setType(form.getType());
        review.setTitle(title);
        review.setText(text);
        review.setSpoiler(form.isSpoiler());
        reviewRepository.save(review);
    }

    @Override
    public void deleteOwn(String login, Long animeId) {
        reviewRepository.findByUserLoginAndAnimeId(login, animeId)
                .ifPresent(reviewRepository::delete);
    }

    @Override
    public void delete(Long id) {
        reviewRepository.delete(get(id));
    }

    @Override
    public Review setHidden(Long id, boolean hidden) {
        Review review = get(id);
        review.setHidden(hidden);
        return review;
    }

    private Review get(Long id) {
        return reviewRepository.findById(id).orElseThrow(() ->
                new NotFoundException("No review with ID: " + id));
    }

    private List<Review> visible(List<Review> reviews, boolean withHidden) {
        return reviews.stream().filter(review -> withHidden || !review.isHidden()).toList();
    }

    /** Browsers send line breaks as two characters but count them as one. */
    private String clean(String text) {
        return text == null ? "" : text.replace("\r\n", "\n").strip();
    }
}
