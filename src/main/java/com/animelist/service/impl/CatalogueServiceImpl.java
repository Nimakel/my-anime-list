package com.animelist.service.impl;

import com.animelist.dto.request.AnimeForm;
import com.animelist.dto.request.CatalogueFilter;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Author;
import com.animelist.model.Series;
import com.animelist.model.Studio;
import com.animelist.repository.AnimeRepository;
import com.animelist.repository.AuthorRepository;
import com.animelist.repository.SeriesRepository;
import com.animelist.repository.StudioRepository;
import com.animelist.service.AnimeService;
import com.animelist.service.CatalogueService;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
    public AnimeForm getForm(Long id) {
        Anime anime = animeService.get(id);
        AnimeForm form = new AnimeForm();
        form.setTitle(anime.getTitle());
        form.setTitleOriginal(anime.getTitleOriginal());
        form.setDescription(anime.getDescription());
        form.setKind(anime.getKind());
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
        form.setStudios(anime.getStudios().stream().map(Studio::getName).sorted()
                .collect(Collectors.joining("\n")));
        form.getAuthors().putAll(anime.getAuthors().stream()
                .sorted((a, b) -> a.getAuthor().getName().compareTo(b.getAuthor().getName()))
                .collect(Collectors.groupingBy(AnimeAuthor::getJob, Collectors.mapping(
                        a -> a.getAuthor().getName(), Collectors.joining("\n")))));
        return form;
    }

    @Override
    public Anime save(Long id, AnimeForm form) {
        Anime anime = id == null ? new Anime() : animeService.get(id);
        anime.setTitle(form.getTitle().strip());
        anime.setTitleOriginal(blankToNull(form.getTitleOriginal()));
        anime.setDescription(blankToNull(form.getDescription()));
        anime.setKind(form.getKind());
        anime.setStatus(form.getStatus());
        anime.setTotalEpisodes(form.getTotalEpisodes());
        anime.setReleasedEpisodes(releasedEpisodes(form));
        anime.setEpisodeMinutes(form.getEpisodeMinutes());
        anime.setReleaseYear(form.getReleaseYear());
        anime.setReleaseSeason(form.getReleaseSeason());
        String series = blankToNull(form.getSeries());
        anime.setSeries(series == null ? null : findOrCreateSeries(series));
        anime.setSeriesPosition(form.getSeriesPosition());
        anime.setStudios(names(form.getStudios()).stream()
                .map(this::findOrCreateStudio).collect(Collectors.toCollection(HashSet::new)));
        Set<AnimeAuthor> authors = new HashSet<>();
        form.getAuthors().forEach((job, names) -> names(names).forEach(
                name -> authors.add(new AnimeAuthor(findOrCreateAuthor(name), job))));
        anime.setAuthors(authors);
        return animeRepository.save(anime);
    }

    private Specification<Anime> matching(CatalogueFilter filter) {
        return (anime, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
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
            if (filter.getAuthor() != null) {
                // One person can have several jobs on a title, so a join would repeat it.
                var jobs = query.subquery(Long.class);
                var other = jobs.from(Anime.class);
                jobs.select(other.get("id")).where(builder.equal(
                        other.join("authors").get("author").get("id"), filter.getAuthor()));
                conditions.add(anime.get("id").in(jobs));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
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

    private Studio findOrCreateStudio(String name) {
        return studioRepository.findFirstByNameIgnoreCaseOrderById(name).orElseGet(() -> {
            Studio studio = new Studio();
            studio.setName(name);
            return studioRepository.save(studio);
        });
    }

    private Author findOrCreateAuthor(String name) {
        return authorRepository.findFirstByNameIgnoreCaseOrderById(name).orElseGet(() -> {
            Author author = new Author();
            author.setName(name);
            return authorRepository.save(author);
        });
    }

    private Set<String> names(String lines) {
        return lines == null ? Set.of() : lines.lines().map(String::strip)
                .filter(name -> !name.isEmpty()).collect(Collectors.toSet());
    }

    private String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
