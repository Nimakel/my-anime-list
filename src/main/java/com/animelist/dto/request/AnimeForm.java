package com.animelist.dto.request;

import com.animelist.model.Anime;
import com.animelist.model.AnimeAuthor;
import com.animelist.model.AnimeHero;
import com.animelist.model.Genre;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.Data;

/**
 * The administrator's form. Studios, authors and heroes are IDs of existing records.
 */
@Data
public class AnimeForm {
    @NotBlank(message = "Укажите название.")
    @Size(max = 500, message = "Название: не больше 500 символов.")
    private String title;
    @Size(max = 500, message = "Оригинальное название: не больше 500 символов.")
    private String titleOriginal;
    @Size(max = 5000, message = "Описание: не больше 5000 символов.")
    private String description;
    @NotNull(message = "Выберите тип.")
    private Anime.Kind kind = Anime.Kind.TV;
    private Set<Genre> genres = EnumSet.noneOf(Genre.class);
    @NotNull(message = "Выберите статус выхода.")
    private Anime.ReleaseStatus status = Anime.ReleaseStatus.FINISHED;
    @Min(value = 1, message = "Всего серий: число от 1.")
    private Integer totalEpisodes;
    @Min(value = 0, message = "Вышло серий: число от 0.")
    private Integer releasedEpisodes;
    @Min(value = 1, message = "Минут в серии: число от 1.")
    private Integer episodeMinutes;
    @Min(value = 1900, message = "Год: от 1900 до 2100.")
    @Max(value = 2100, message = "Год: от 1900 до 2100.")
    private Integer releaseYear;
    private Anime.ReleaseSeason releaseSeason;
    @Size(max = 255, message = "Серия: не больше 255 символов.")
    private String series;
    @Min(value = 1, message = "Номер в серии: число от 1.")
    private Integer seriesPosition;
    private List<Long> studios = new ArrayList<>();
    private Map<AnimeAuthor.Job, List<Long>> authors = new EnumMap<>(AnimeAuthor.Job.class);
    private Map<AnimeHero.HeroRole, List<Long>> heroes = new EnumMap<>(AnimeHero.HeroRole.class);

    @AssertTrue(message = "Вышло серий не может быть больше, чем всего.")
    public boolean isEpisodeCountPossible() {
        return totalEpisodes == null || releasedEpisodes == null
                || releasedEpisodes <= totalEpisodes;
    }

    @AssertTrue(message = "Чтобы тайтл попал в хронологию, укажите и серию, и номер в ней.")
    public boolean isSeriesComplete() {
        return (series == null || series.isBlank()) == (seriesPosition == null);
    }
}
