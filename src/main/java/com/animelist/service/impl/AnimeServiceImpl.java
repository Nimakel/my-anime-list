package com.animelist.service.impl;

import com.animelist.exception.NotFoundException;
import com.animelist.lib.NameMatcher;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeHero;
import com.animelist.model.Author;
import com.animelist.model.Hero;
import com.animelist.repository.AnimeRepository;
import com.animelist.repository.ImageRepository;
import com.animelist.repository.SeriesRepository;
import com.animelist.service.AnimeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Service
@Transactional
public class AnimeServiceImpl implements AnimeService {
    private final AnimeRepository animeRepository;
    private final SeriesRepository seriesRepository;
    private final ImageRepository imageRepository;

    @Override
    public Anime add(Anime anime) {
        return animeRepository.save(anime);
    }

    @Override
    public Anime get(Long id) {
        return animeRepository.findById(id).orElseThrow(() ->
                new NotFoundException("Can't get Anime from DB by ID: " + id));
    }

    @Override
    public Anime update(Long id, Anime anime) {
        Anime reference = animeRepository.findById(id).orElseThrow(() ->
                new NotFoundException("Can't get Anime from DB for update by ID: " + id));
        reference.setTitle(anime.getTitle());
        reference.setTitleOriginal(anime.getTitleOriginal());
        reference.setDescription(anime.getDescription());
        reference.setSeries(anime.getSeries());
        reference.setSeriesPosition(anime.getSeriesPosition());
        reference.setStatus(anime.getStatus());
        reference.setTotalEpisodes(anime.getTotalEpisodes());
        reference.setReleasedEpisodes(anime.getReleasedEpisodes());
        reference.setEpisodeMinutes(anime.getEpisodeMinutes());
        reference.setKind(anime.getKind());
        reference.setReleaseYear(anime.getReleaseYear());
        reference.setReleaseSeason(anime.getReleaseSeason());
        reference.setGenres(anime.getGenres());
        reference.setStudios(anime.getStudios());
        reference.setAuthors(anime.getAuthors());
        reference.setHeroes(anime.getHeroes());
        return animeRepository.save(reference);
    }

    @Override
    public void setHidden(Long id, boolean hidden) {
        get(id).setHidden(hidden);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Anime> findHidden() {
        return animeRepository.findAllByHiddenTrueOrderByTitleAscIdAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isHidden(Long id) {
        return animeRepository.existsByIdAndHiddenTrue(id);
    }

    @Override
    public void delete(Long id) {
        Anime anime = get(id);
        if (!anime.isHidden()) {
            throw new NotFoundException("Only a hidden record can be deleted, ID: " + id);
        }
        animeRepository.delete(anime);
        animeRepository.flush();
        if (anime.getImageId() != null) {
            imageRepository.deleteById(anime.getImageId());
        }
        seriesRepository.deleteEmpty();
    }

    @Override
    public UserContent countUserContent(Long id) {
        return animeRepository.countUserContent(id);
    }

    @Override
    public List<Anime> findAllByStudioId(Long id) {
        return animeRepository.findAllByStudioId(id);
    }

    @Override
    public List<Anime> findAllByAuthorId(Long id) {
        return animeRepository.findAllByAuthorId(id);
    }

    @Override
    public List<Anime> findAllByHeroId(Long id) {
        return animeRepository.findAllByHeroId(id);
    }

    @Override
    public List<Anime> findAllWithHeroes() {
        return animeRepository.findAllWithHeroes();
    }

    @Override
    public List<Anime> findAllBySeriesId(Long id) {
        return animeRepository.findAllBySeriesIdOrderBySeriesPosition(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Anime> search(String query) {
        String typed = NameMatcher.sound(query);
        if (typed.isEmpty()) {
            return List.of();
        }
        record Match(Anime anime, int rank) {
        }
        return animeRepository.findAll().stream()
                .map(anime -> new Match(anime, rank(anime, typed)))
                .filter(match -> match.rank() < NameMatcher.NO_MATCH)
                .sorted(Comparator.comparingInt(Match::rank)
                        .thenComparing(match -> match.anime().getReleaseYear(),
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(match -> match.anime().getTitle()))
                .map(Match::anime).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, String> getNames(Collection<Long> ids) {
        return animeRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Anime::getId, Anime::getTitle));
    }

    @Override
    public void setWorks(Author person, Map<AnimeAuthor.Job, List<Long>> works) {
        Map<Long, Set<AnimeAuthor.Job>> jobs = new HashMap<>();
        works.forEach((job, ids) -> ids.forEach(id ->
                jobs.computeIfAbsent(id, i -> EnumSet.noneOf(AnimeAuthor.Job.class)).add(job)));
        for (Anime anime : titles(findAllByAuthorId(person.getId()), jobs.keySet())) {
            Set<AnimeAuthor.Job> wanted = jobs.getOrDefault(anime.getId(), Set.of());
            anime.getAuthors().removeIf(link -> link.getAuthor().getId().equals(person.getId())
                    && !wanted.contains(link.getJob()));
            wanted.forEach(job -> anime.getAuthors().add(new AnimeAuthor(person, job)));
        }
    }

    @Override
    public void setWorks(Hero hero, Map<AnimeHero.HeroRole, List<Long>> works) {
        // Chosen in several lists by mistake, a title keeps the most important role.
        Map<Long, AnimeHero.HeroRole> roles = new HashMap<>();
        new TreeMap<>(works).forEach((role, ids) -> ids.forEach(id -> roles.putIfAbsent(id, role)));
        for (Anime anime : titles(findAllByHeroId(hero.getId()), roles.keySet())) {
            AnimeHero.HeroRole wanted = roles.get(anime.getId());
            anime.getHeroes().removeIf(link -> link.getHero().getId().equals(hero.getId())
                    && link.getRole() != wanted);
            if (wanted != null) {
                anime.getHeroes().add(new AnimeHero(hero, wanted));
            }
        }
    }

    /** Titles that are linked now together with those that have to be. */
    private Set<Anime> titles(List<Anime> linked, Set<Long> wanted) {
        Set<Anime> result = new HashSet<>(linked);
        result.addAll(animeRepository.findAllById(wanted));
        return result;
    }

    private int rank(Anime anime, String typed) {
        String series = anime.getSeries() == null ? null : anime.getSeries().getName();
        return Stream.of(anime.getTitle(), anime.getTitleOriginal(), series)
                .filter(Objects::nonNull).map(NameMatcher::sound)
                .mapToInt(name -> name.equals(typed) ? 0 : name.startsWith(typed) ? 1
                        : name.contains(typed) ? 2 : NameMatcher.NO_MATCH)
                .min().orElse(NameMatcher.NO_MATCH);
    }
}
