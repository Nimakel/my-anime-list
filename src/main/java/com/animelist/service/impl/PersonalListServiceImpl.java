package com.animelist.service.impl;

import com.animelist.dto.request.ListFilter;
import com.animelist.dto.response.AverageScore;
import com.animelist.dto.response.ListEntry;
import com.animelist.dto.response.Profile;
import com.animelist.dto.response.RatingSummary;
import com.animelist.dto.response.TopEntry;
import com.animelist.exception.ListRuleException;
import com.animelist.exception.NotFoundException;
import com.animelist.model.Anime;
import com.animelist.model.Order;
import com.animelist.model.Order.ListStatus;
import com.animelist.model.Rating;
import com.animelist.model.User;
import com.animelist.repository.OrderRepository;
import com.animelist.repository.RatingRepository;
import com.animelist.repository.UserRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.PersonalListService;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class PersonalListServiceImpl implements PersonalListService {
    private final OrderRepository orderRepository;
    private final RatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final AnimeService animeService;

    @Override
    @Transactional(readOnly = true)
    public Profile getProfile(String login, ListFilter filter, boolean withPrivateNotes) {
        User user = userRepository.findByLoginIgnoreCase(login).orElseThrow(() ->
                new NotFoundException("No user with login: " + login));
        List<Rating> ratings =
                ratingRepository.findAllByUserIdOrderByUpdatedAtDescIdDesc(user.getId()).stream()
                        .filter(rating -> !rating.getAnime().isHidden()).toList();
        Map<Long, Integer> scores = ratings.stream().collect(
                Collectors.toMap(rating -> rating.getAnime().getId(), Rating::getScore));
        List<ListEntry> all = orderRepository.findAllByUserId(user.getId()).stream()
                .filter(order -> !order.getAnime().isHidden())
                .map(order -> entry(order, scores.get(order.getAnime().getId()),
                        withPrivateNotes)).toList();
        Set<Long> listed = all.stream().map(entry -> entry.anime().getId())
                .collect(Collectors.toSet());
        OptionalDouble average = ratings.stream().mapToInt(Rating::getScore).average();
        return new Profile(user.getLogin(),
                all.stream().filter(matching(filter)).sorted(order(filter.getSort())).toList(),
                all.stream().collect(
                        Collectors.groupingBy(ListEntry::status, Collectors.counting())),
                all.size(),
                all.stream().mapToLong(ListEntry::episodesWatched).sum(),
                average.isPresent() ? average.getAsDouble() : null,
                ratings.stream().filter(r -> !listed.contains(r.getAnime().getId())).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ListEntry> findEntry(String login, Long animeId) {
        return orderRepository.findByUserLoginAndAnimeId(login, animeId)
                .map(order -> entry(order, findScore(login, animeId).orElse(null), true));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Integer> findScore(String login, Long animeId) {
        return ratingRepository.findByUserLoginAndAnimeId(login, animeId).map(Rating::getScore);
    }

    @Override
    @Transactional(readOnly = true)
    public RatingSummary getRatingSummary(Long animeId) {
        return ratingRepository.getSummary(animeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopEntry> getTop() {
        return getTop(TOP_SIZE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopEntry> getTop(int size) {
        return ratingRepository.findTop(TOP_EXTRA_VOTES, Limit.of(size));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Double> getAverages(Collection<Long> animeIds) {
        return ratingRepository.findAverages(animeIds).stream()
                .collect(Collectors.toMap(AverageScore::animeId, AverageScore::average));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ListEntry> getWatching(String login, int limit) {
        return userRepository.findByLoginIgnoreCase(login).stream()
                .flatMap(user -> orderRepository.findAllByUserId(user.getId()).stream())
                .filter(order -> order.getStatus() == ListStatus.WATCHING
                        && !order.getAnime().isHidden())
                .map(order -> entry(order, null, true))
                .sorted(order(ListFilter.Sorting.RECENT)).limit(limit).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Integer> findTopPlace(Long animeId) {
        int index = getTop().stream().map(entry -> entry.anime().getId()).toList()
                .indexOf(animeId);
        return index < 0 ? Optional.empty() : Optional.of(index + 1);
    }

    @Override
    public void setStatus(String login, Long animeId, ListStatus status) {
        User user = lock(login);
        Anime anime = animeService.get(animeId);
        if (status == ListStatus.COMPLETED && !anime.isFinished()) {
            throw new ListRuleException("«Просмотрено» можно поставить, когда выйдут все серии.");
        }
        Order order = orderRepository.findByUserLoginAndAnimeId(login, animeId)
                .orElseGet(() -> {
                    Order created = new Order();
                    created.setUser(user);
                    created.setAnime(anime);
                    return created;
                });
        order.setStatus(status);
        if (status == ListStatus.COMPLETED && anime.getReleasedEpisodes() > 0) {
            order.setEpisodesWatched(anime.getReleasedEpisodes());
        }
        orderRepository.save(order);
    }

    @Override
    public void setEpisodes(String login, Long animeId, int episodes) {
        lock(login);
        Order order = getOrder(login, animeId);
        Anime anime = order.getAnime();
        if (episodes < 0 || episodes > anime.getWatchableEpisodes()) {
            throw new ListRuleException("Просмотрено серий: число от 0 до "
                    + anime.getWatchableEpisodes() + ".");
        }
        if (episodes == order.getEpisodesWatched()) {
            return;
        }
        order.setEpisodesWatched(episodes);
        if (anime.isFinished() && episodes == anime.getReleasedEpisodes()) {
            order.setStatus(ListStatus.COMPLETED);
        } else if (order.getStatus() == ListStatus.COMPLETED
                || order.getStatus() == ListStatus.PLANNED && episodes > 0) {
            order.setStatus(ListStatus.WATCHING);
        }
    }

    @Override
    public void setNote(String login, Long animeId, String note, boolean visibleToGuests) {
        lock(login);
        // Browsers send line breaks as two characters but count them as one.
        String text = note.replace("\r\n", "\n").strip();
        if (text.length() > MAX_NOTE_LENGTH) {
            throw new ListRuleException("Заметка: не больше " + MAX_NOTE_LENGTH + " символов.");
        }
        Order order = getOrder(login, animeId);
        order.setNote(text.isEmpty() ? null : text);
        // An empty note forgets the choice, so that the next one starts private again.
        order.setNotePublic(visibleToGuests && !text.isEmpty());
    }

    @Override
    public void remove(String login, Long animeId) {
        lock(login);
        orderRepository.findByUserLoginAndAnimeId(login, animeId)
                .ifPresent(orderRepository::delete);
    }

    @Override
    public void rate(String login, Long animeId, Integer score) {
        User user = lock(login);
        Optional<Rating> existing = ratingRepository.findByUserLoginAndAnimeId(login, animeId);
        if (score == null) {
            existing.ifPresent(ratingRepository::delete);
            return;
        }
        if (score < 1 || score > 10) {
            throw new ListRuleException("Оценка: число от 1 до 10.");
        }
        Anime anime = animeService.get(animeId);
        if (!anime.isOut()) {
            throw new ListRuleException("Оценить тайтл можно после выхода первой серии.");
        }
        Rating rating = existing.orElseGet(() -> {
            Rating created = new Rating();
            created.setUser(user);
            created.setAnime(anime);
            return created;
        });
        rating.setScore(score);
        ratingRepository.save(rating);
    }

    private User lock(String login) {
        return userRepository.findByLoginForUpdate(login).orElseThrow(() ->
                new NotFoundException("No user with login: " + login));
    }

    private Order getOrder(String login, Long animeId) {
        return orderRepository.findByUserLoginAndAnimeId(login, animeId).orElseThrow(() ->
                new ListRuleException("Этого тайтла уже нет в вашем списке."));
    }

    private ListEntry entry(Order order, Integer score, boolean withPrivateNotes) {
        boolean noteVisible = withPrivateNotes || order.isNotePublic();
        return new ListEntry(order.getAnime(), order.getStatus(), order.getEpisodesWatched(),
                score, noteVisible ? order.getNote() : null, order.isNotePublic(),
                order.getChangesDate());
    }

    private Predicate<ListEntry> matching(ListFilter filter) {
        String query = filter.getQ() == null ? "" : normalize(filter.getQ().strip());
        return entry -> (filter.getStatus() == null || filter.getStatus() == entry.status())
                && (normalize(entry.anime().getTitle()).contains(query)
                || entry.anime().getTitleOriginal() != null
                && normalize(entry.anime().getTitleOriginal()).contains(query));
    }

    private Comparator<ListEntry> order(ListFilter.Sorting sorting) {
        Comparator<ListEntry> byTitle =
                Comparator.comparing(entry -> normalize(entry.anime().getTitle()));
        return switch (sorting == null ? ListFilter.Sorting.RECENT : sorting) {
            case RECENT -> Comparator.comparing(ListEntry::changedAt).reversed()
                    .thenComparing(byTitle);
            case TITLE -> byTitle;
            case SCORE -> Comparator.comparing(ListEntry::score,
                    Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(byTitle);
            // Titles with nothing left to watch go last.
            case LEFT -> Comparator.comparing((ListEntry entry) -> entry.episodesLeft() == 0)
                    .thenComparing(ListEntry::episodesLeft).thenComparing(byTitle);
        };
    }

    private String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replace('ё', 'е');
    }
}
