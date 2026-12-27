package com.animelist.service.impl;

import com.animelist.dto.request.AnimeForm;
import com.animelist.dto.request.CatalogueFilter;
import com.animelist.dto.request.RandomFilter;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeHero;
import com.animelist.model.Genre;
import com.animelist.model.Series;
import com.animelist.model.Studio;
import com.animelist.repository.AnimeRepository;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.HeroRepository;
import com.animelist.repository.SeriesRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.CatalogueService;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class CatalogueServiceImpl implements CatalogueService {
    private static final int PAGE_SIZE = 36;
    private static final Sort BY_TITLE = Sort.by("title", "id");
    private static final Sort NEW_FIRST = Sort.by(
            Sort.Order.desc("releaseYear").nullsLast()).and(BY_TITLE);

    private final AnimeRepository animeRepository;
    private final SeriesRepository seriesRepository;
    private final StudioRepository studioRepository;
    private final AuthorRepository authorRepository;
    private final HeroRepository heroRepository;
    private final AnimeService animeService;

    @Override
    @Transactional(readOnly = true)
    public Page<Anime> find(CatalogueFilter filter, int page) {
        Sort sort = filter.getSort() == CatalogueFilter.Sorting.TITLE ? BY_TITLE : NEW_FIRST;
        return animeRepository.findAll(matching(filter),
                PageRequest.of(Math.max(page, 1) - 1, PAGE_SIZE, sort));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Anime> findAiring(int limit) {
        return animeRepository.findAll((anime, query, builder) -> builder.and(
                builder.isFalse(anime.get("hidden")),
                builder.equal(anime.get("status"), Anime.ReleaseStatus.AIRING),
                notForAdults(anime, builder)),
                PageRequest.of(0, limit, NEW_FIRST)).getContent();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Anime> findRandom(RandomFilter filter) {
        Specification<Anime> matching = (anime, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>(
                    genres(filter.getGenre(), anime, builder));
            conditions.add(builder.isFalse(anime.get("hidden")));
            if (!filter.getGenre().contains(Genre.HENTAI)) {
                conditions.add(notForAdults(anime, builder));
            }
            if (filter.getFrom() != null) {
                conditions.add(builder.greaterThanOrEqualTo(
                        anime.get("releaseYear"), filter.getFrom()));
            }
            if (filter.getTo() != null) {
                conditions.add(builder.lessThanOrEqualTo(
                        anime.get("releaseYear"), filter.getTo()));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
        long count = animeRepository.count(matching);
        return count == 0 ? Optional.empty() : animeRepository.findAll(matching, PageRequest.of(
                ThreadLocalRandom.current().nextInt((int) count), 1, Sort.by("id")))
                .stream().findFirst();
    }

    /** Such titles are shown only to those who look for them. */
    private Predicate notForAdults(Root<Anime> anime, CriteriaBuilder builder) {
        return builder.isNotMember(Genre.HENTAI, anime.<Collection<Genre>>get("genres"));
    }

    @Override
    @Transactional(readOnly = true)
    public AnimeForm getForm(Long id) {
        Anime anime = animeService.get(id);
        AnimeForm form = new AnimeForm();
        form.setTitle(anime.getTitle());
        form.setTitleOriginal(anime.getTitleOriginal());
        form.setDescription(anime.getDescription());
        form.setKind(anime.getKind());
        form.getGenres().addAll(anime.getGenres());
        form.setStatus(anime.getStatus());
        form.setTotalEpisodes(anime.getTotalEpisodes());
        form.setReleasedEpisodes(anime.getReleasedEpisodes());
        form.setEpisodeMinutes(anime.getEpisodeMinutes());
        form.setReleaseYear(anime.getReleaseYear());
        form.setReleaseSeason(anime.getReleaseSeason());
        if (anime.getSeries() != null) {
            form.setSeries(anime.getSeries().getName());
        }
        form.setSeriesPosition(anime.getSeriesPosition());
        form.setStudios(anime.getStudios().stream()
                .sorted(Comparator.comparing(Studio::getName)).map(Studio::getId).toList());
        form.getAuthors().putAll(anime.getAuthors().stream()
                .sorted(Comparator.comparing(a -> a.getAuthor().getName()))
                .collect(Collectors.groupingBy(AnimeAuthor::getJob, Collectors.mapping(
                        a -> a.getAuthor().getId(), Collectors.toList()))));
        form.getHeroes().putAll(anime.getHeroes().stream()
                .sorted(Comparator.comparing(h -> h.getHero().getName()))
                .collect(Collectors.groupingBy(AnimeHero::getRole, Collectors.mapping(
                        h -> h.getHero().getId(), Collectors.toList()))));
        return form;
    }

    @Override
    public Anime save(Long id, AnimeForm form) {
        Anime anime = id == null ? new Anime() : animeService.get(id);
        anime.setTitle(form.getTitle().strip());
        anime.setTitleOriginal(blankToNull(form.getTitleOriginal()));
        anime.setDescription(blankToNull(form.getDescription()));
        anime.setKind(form.getKind());
        anime.setGenres(new HashSet<>(form.getGenres()));
        anime.setStatus(form.getStatus());
        anime.setTotalEpisodes(form.getTotalEpisodes());
        anime.setReleasedEpisodes(releasedEpisodes(form));
        anime.setEpisodeMinutes(form.getEpisodeMinutes());
        anime.setReleaseYear(form.getReleaseYear());
        anime.setReleaseSeason(form.getReleaseSeason());
        String series = blankToNull(form.getSeries());
        anime.setSeries(series == null ? null : findOrCreateSeries(series));
        anime.setSeriesPosition(form.getSeriesPosition());
        anime.setStudios(new HashSet<>(studioRepository.findAllById(form.getStudios())));
        Set<AnimeAuthor> authors = new HashSet<>();
        form.getAuthors().forEach((job, ids) -> authorRepository.findAllById(ids).forEach(
                author -> authors.add(new AnimeAuthor(author, job))));
        anime.setAuthors(authors);
        // Chosen in several lists by mistake, a hero keeps the most important role.
        Map<Long, AnimeHero.HeroRole> roles = new HashMap<>();
        form.getHeroes().forEach((role, ids) -> ids.forEach(hero -> roles.putIfAbsent(hero, role)));
        anime.setHeroes(heroRepository.findAllById(roles.keySet()).stream()
                .map(hero -> new AnimeHero(hero, roles.get(hero.getId())))
                .collect(Collectors.toSet()));
        return animeRepository.save(anime);
    }

    private Specification<Anime> matching(CatalogueFilter filter) {
        return (anime, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(builder.isFalse(anime.get("hidden")));
            String text = blankToNull(filter.getQ());
            if (text != null) {
                String pattern = "%" + normalize(text).replaceAll("([\\\\%_])", "\\\\$1") + "%";
                conditions.add(builder.or(
                        contains(builder, anime.get("title"), pattern),
                        contains(builder, anime.get("titleOriginal"), pattern),
                        contains(builder, anime.join("series", JoinType.LEFT).get("name"),
                                pattern)));
            }
            if (filter.getKind() != null) {
                conditions.add(builder.equal(anime.get("kind"), filter.getKind()));
            }
            if (filter.getStudio() != null) {
                conditions.add(builder.equal(
                        anime.join("studios").get("id"), filter.getStudio()));
            }
            conditions.addAll(genres(filter.getGenre(), anime, builder));
            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }

    private List<Predicate> genres(List<Genre> genres, Root<Anime> anime,
                                   CriteriaBuilder builder) {
        return genres.stream().filter(Objects::nonNull).map(genre -> builder.isMember(
                genre, anime.<Collection<Genre>>get("genres"))).toList();
    }

    private Predicate contains(CriteriaBuilder builder, Expression<String> field, String pattern) {
        return builder.like(builder.function("replace", String.class, builder.lower(field),
                builder.literal("ё"), builder.literal("е")), pattern, '\\');
    }

    private String normalize(String text) {
        return text.toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    private int releasedEpisodes(AnimeForm form) {
        if (form.getStatus() == Anime.ReleaseStatus.FINISHED && form.getTotalEpisodes() != null) {
            return form.getTotalEpisodes();
        }
        return form.getReleasedEpisodes() == null ? 0 : form.getReleasedEpisodes();
    }

    private Series findOrCreateSeries(String name) {
        return seriesRepository.findFirstByNameIgnoreCaseOrderById(name).orElseGet(() -> {
            Series series = new Series();
            series.setName(name);
            return seriesRepository.save(series);
        });
    }

    private String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
