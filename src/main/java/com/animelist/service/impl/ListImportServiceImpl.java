package com.animelist.service.impl;

import com.animelist.dto.response.ImportReport;
import com.animelist.dto.response.ImportReport.Line;
import com.animelist.exception.NotFoundException;
import com.animelist.lib.ListFile;
import com.animelist.model.Anime;
import com.animelist.model.Order;
import com.animelist.model.Order.ListStatus;
import com.animelist.model.Rating;
import com.animelist.model.User;
import com.animelist.repository.AnimeRepository;
import com.animelist.repository.OrderRepository;
import com.animelist.repository.RatingRepository;
import com.animelist.repository.UserRepository;
import com.animelist.service.ListImportService;
import com.animelist.service.PersonalListService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@AllArgsConstructor
@Service
@Transactional
public class ListImportServiceImpl implements ListImportService {
    private final AnimeRepository animeRepository;
    private final OrderRepository orderRepository;
    private final RatingRepository ratingRepository;
    private final UserRepository userRepository;

    @Override
    public ImportReport importList(String login, byte[] file, boolean update) {
        List<ListFile.Entry> entries = ListFile.read(file);
        User user = userRepository.findByLoginForUpdate(login).orElseThrow(() ->
                new NotFoundException("No user with login: " + login));
        Map<Long, Order> orders = orderRepository.findAllByUserId(user.getId()).stream()
                .collect(Collectors.toMap(order -> order.getAnime().getId(), Function.identity()));
        Map<Long, Rating> ratings = ratingRepository
                .findAllByUserIdOrderByUpdatedAtDescIdDesc(user.getId()).stream()
                .collect(Collectors.toMap(r -> r.getAnime().getId(), Function.identity()));
        Titles titles = new Titles();
        Set<Long> seen = new HashSet<>();
        List<Line> kept = new ArrayList<>();
        List<Line> changed = new ArrayList<>();
        List<Line> missing = new ArrayList<>();
        List<Line> broken = new ArrayList<>();
        int added = 0;
        int updated = 0;
        for (ListFile.Entry entry : entries) {
            if (entry.problem() != null) {
                broken.add(new Line(entry.name(), entry.problem(), null, entry.malId()));
                continue;
            }
            Anime anime = titles.find(entry);
            if (anime == null) {
                missing.add(new Line(entry.name(), entry.status().getLabel(), null,
                        entry.malId()));
                continue;
            }
            if (!seen.add(anime.getId())) {
                broken.add(new Line(entry.name(), "Повтор: этот тайтл уже был в файле.",
                        anime.getId(), entry.malId()));
                continue;
            }
            Order order = orders.get(anime.getId());
            if (order != null && !update) {
                kept.add(new Line(anime.getTitle(), order.getStatus().getLabel(),
                        anime.getId(), entry.malId()));
                continue;
            }
            if (order == null) {
                order = new Order();
                order.setUser(user);
                order.setAnime(anime);
                added++;
            } else {
                updated++;
            }
            List<String> notes = new ArrayList<>();
            fill(order, entry, notes);
            orderRepository.save(order);
            rate(user, anime, entry, ratings.get(anime.getId()), update, notes);
            if (!notes.isEmpty()) {
                changed.add(new Line(anime.getTitle(), String.join(" ", notes), anime.getId(),
                        entry.malId()));
            }
        }
        return new ImportReport(entries.size(), added, updated, kept, changed, missing, broken);
    }

    /** Follows the same rules as changes made by hand. */
    private void fill(Order order, ListFile.Entry entry, List<String> notes) {
        Anime anime = order.getAnime();
        ListStatus status = entry.status();
        int episodes = entry.episodes();
        if (entry.rewatching()) {
            notes.add("Статуса «Пересматриваю» на сайте нет, поэтому «" + status.getLabel()
                    + "».");
        }
        if (status == ListStatus.COMPLETED && !anime.isFinished()) {
            status = ListStatus.WATCHING;
            notes.add("Тайтл ещё выходит, поэтому статус «" + status.getLabel() + "».");
        }
        if (status == ListStatus.COMPLETED && anime.getReleasedEpisodes() > 0) {
            episodes = anime.getReleasedEpisodes();
        } else if (episodes > anime.getWatchableEpisodes()) {
            episodes = anime.getWatchableEpisodes();
            notes.add("В файле просмотрено серий: " + entry.episodes() + ", на сайте вышло "
                    + episodes + ".");
        }
        order.setStatus(status);
        order.setEpisodesWatched(episodes);
        String note = entry.note();
        if (note != null) {
            if (note.length() > PersonalListService.MAX_NOTE_LENGTH) {
                note = note.substring(0, PersonalListService.MAX_NOTE_LENGTH);
                notes.add("Заметка сокращена до " + note.length() + " символов.");
            }
            // The user has not agreed to show the text from the other site to guests.
            order.setNotePublic(order.isNotePublic() && note.equals(order.getNote()));
            order.setNote(note);
        }
    }

    private void rate(User user, Anime anime, ListFile.Entry entry, Rating existing,
                      boolean update, List<String> notes) {
        if (entry.score() == null || existing != null && !update) {
            return;
        }
        if (!anime.isOut()) {
            notes.add("Оценка не перенесена: тайтл ещё не вышел.");
            return;
        }
        Rating rating = existing;
        if (rating == null) {
            rating = new Rating();
            rating.setUser(user);
            rating.setAnime(anime);
        }
        rating.setScore(entry.score());
        ratingRepository.save(rating);
    }

    /**
     * Finds titles by the number on MyAnimeList, and by name when a number is not known.
     * Hidden titles are not found.
     */
    private class Titles {
        private final Map<Long, Anime> byId = animeRepository.findAll().stream()
                .filter(anime -> !anime.isHidden())
                .collect(Collectors.toMap(Anime::getId, Function.identity()));
        private final Map<String, Anime> byNumber = new HashMap<>();
        private final Map<String, List<Anime>> byName;
        private final Set<Anime> numbered;

        Titles() {
            animeRepository.findMyAnimeListIds().stream()
                    .filter(link -> byId.containsKey(link.animeId())).forEach(link ->
                            byNumber.put(link.externalId(), byId.get(link.animeId())));
            numbered = new HashSet<>(byNumber.values());
            byName = new HashMap<>();
            byId.values().forEach(anime -> Stream.of(anime.getTitle(), anime.getTitleOriginal())
                    .filter(name -> name != null).map(this::simple)
                    .filter(name -> !name.isEmpty()).distinct()
                    .forEach(name -> byName.computeIfAbsent(name, n -> new ArrayList<>())
                            .add(anime)));
        }

        Anime find(ListFile.Entry entry) {
            Anime found = entry.malId() == null ? null
                    : byNumber.get(String.valueOf(entry.malId()));
            if (found != null) {
                return found;
            }
            // Another number means another title, even when the names are the same.
            List<Anime> named = entry.names().stream()
                    .flatMap(name -> byName.getOrDefault(simple(name), List.of()).stream())
                    .filter(anime -> entry.malId() == null || !numbered.contains(anime))
                    .distinct().toList();
            return named.size() == 1 ? named.getFirst() : null;
        }

        private String simple(String name) {
            return name.toLowerCase(Locale.ROOT).replace('ё', 'е')
                    .replaceAll("[^\\p{L}\\p{N}]+", "");
        }
    }
}
