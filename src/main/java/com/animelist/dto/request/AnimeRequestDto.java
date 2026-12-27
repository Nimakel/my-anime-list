package com.animelist.dto.request;

import com.animelist.dto.AnimeAuthorDto;
import com.animelist.model.Anime;
import java.util.List;
import lombok.Data;

@Data
public class AnimeRequestDto {
    private String title;
    private String titleOriginal;
    private String description;
    private Long seriesId;
    private Integer seriesPosition;
    private Anime.ReleaseStatus status;
    private Integer totalEpisodes;
    private int releasedEpisodes;
    private Integer episodeMinutes;
    private Anime.Kind kind;
    private Integer releaseYear;
    private Anime.ReleaseSeason releaseSeason;
    private List<AnimeAuthorDto> authors;
    private List<Long> studioIds;
}
