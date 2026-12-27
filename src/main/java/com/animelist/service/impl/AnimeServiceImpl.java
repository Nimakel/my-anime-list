package com.animelist.service.impl;

import com.animelist.exception.NotFoundException;
import com.animelist.model.Anime;
import com.animelist.repository.AnimeRepository;
import com.animelist.repository.ImageRepository;
import com.animelist.repository.SeriesRepository;
import com.animelist.service.AnimeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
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
        reference.setStudios(anime.getStudios());
        reference.setAuthors(anime.getAuthors());
        reference.setHeroes(anime.getHeroes());
        return animeRepository.save(reference);
    }

    @Override
    public void delete(Long id) {
        Anime anime = get(id);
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
        return animeRepository.findAllByHeroesIsNotEmptyOrderByTitleAscIdAsc();
    }

    @Override
    public List<Anime> findAllBySeriesId(Long id) {
        return animeRepository.findAllBySeriesIdOrderBySeriesPosition(id);
    }
}
