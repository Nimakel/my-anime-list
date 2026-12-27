package com.animelist.service.mapper.impl;

import com.animelist.dto.AnimeAuthorDto;
import com.animelist.dto.request.AnimeRequestDto;
import com.animelist.dto.response.AnimeResponseDto;
import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.Studio;
import com.animelist.service.AuthorService;
import com.animelist.service.SeriesService;
import com.animelist.service.StudioService;
import com.animelist.service.mapper.MapperToDto;
import com.animelist.service.mapper.MapperToModel;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;

@AllArgsConstructor
@Component
public class AnimeMapper implements MapperToModel<AnimeRequestDto, Anime>,
        MapperToDto<Anime, AnimeResponseDto> {
    private final AuthorService authorService;
    private final StudioService studioService;
    private final SeriesService seriesService;

    @Override
    public AnimeResponseDto mapToDto(Anime anime) {
        AnimeResponseDto responseDto = new AnimeResponseDto();
        responseDto.setId(anime.getId());
        responseDto.setTitle(anime.getTitle());
        responseDto.setTitleOriginal(anime.getTitleOriginal());
        responseDto.setDescription(anime.getDescription());
        responseDto.setSeriesPosition(anime.getSeriesPosition());
        responseDto.setStatus(anime.getStatus());
        responseDto.setTotalEpisodes(anime.getTotalEpisodes());
        responseDto.setReleasedEpisodes(anime.getReleasedEpisodes());
        responseDto.setEpisodeMinutes(anime.getEpisodeMinutes());
        responseDto.setKind(anime.getKind());
        responseDto.setReleaseYear(anime.getReleaseYear());
        responseDto.setReleaseSeason(anime.getReleaseSeason());
        if (anime.getSeries() != null) {
            responseDto.setSeriesId(anime.getSeries().getId());
        }
        responseDto.setAuthors(anime.getAuthors().stream()
                .map(a -> new AnimeAuthorDto(a.getAuthor().getId(), a.getJob()))
                .toList());
        responseDto.setStudioIds(anime.getStudios().stream().map(Studio::getId).toList());
        return responseDto;
    }

    @Override
    public Anime mapToModel(AnimeRequestDto animeRequestDto) {
        Anime anime = new Anime();
        anime.setTitle(animeRequestDto.getTitle());
        anime.setTitleOriginal(animeRequestDto.getTitleOriginal());
        anime.setDescription(animeRequestDto.getDescription());
        anime.setSeriesPosition(animeRequestDto.getSeriesPosition());
        anime.setStatus(animeRequestDto.getStatus());
        anime.setTotalEpisodes(animeRequestDto.getTotalEpisodes());
        anime.setReleasedEpisodes(animeRequestDto.getReleasedEpisodes());
        anime.setEpisodeMinutes(animeRequestDto.getEpisodeMinutes());
        anime.setKind(animeRequestDto.getKind());
        anime.setReleaseYear(animeRequestDto.getReleaseYear());
        anime.setReleaseSeason(animeRequestDto.getReleaseSeason());
        if (animeRequestDto.getSeriesId() != null) {
            anime.setSeries(seriesService.get(animeRequestDto.getSeriesId()));
        }
        anime.setAuthors(getAuthors(animeRequestDto.getAuthors()));
        anime.setStudios(getStudios(animeRequestDto.getStudioIds()));
        return anime;
    }

    private Set<AnimeAuthor> getAuthors(List<AnimeAuthorDto> authors) {
        return authors.stream()
                .map(a -> new AnimeAuthor(authorService.get(a.authorId()), a.job()))
                .collect(Collectors.toSet());
    }

    private Set<Studio> getStudios(List<Long> ids) {
        return ids.stream()
                .map(studioService::get)
                .collect(Collectors.toSet());
    }
}
