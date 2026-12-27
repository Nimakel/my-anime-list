package com.animelist.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

/**
 * One season with its own page, ratings, reviews and comments.
 * Seasons of the same anime are linked by {@link Series}.
 */
@Entity
@Getter
@Setter
@Table(name = "animes")
public class Anime implements Illustrated {
    private static final int MAX_EPISODES = 9999;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String titleOriginal;
    private String description;
    private Long imageId;
    /** Only administrators see a hidden record. */
    @Column(name = "is_hidden")
    private boolean hidden;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "series_id")
    private Series series;
    private Integer seriesPosition;
    @Enumerated(EnumType.STRING)
    private ReleaseStatus status;
    private Integer totalEpisodes;
    private int releasedEpisodes;
    private Integer episodeMinutes;
    @Enumerated(EnumType.STRING)
    private Kind kind;
    private Integer releaseYear;
    @Enumerated(EnumType.STRING)
    private ReleaseSeason releaseSeason;
    @ElementCollection
    @CollectionTable(name = "animes_genres", joinColumns = @JoinColumn(name = "anime_id"))
    @Column(name = "genre")
    @Enumerated(EnumType.STRING)
    @BatchSize(size = 50)
    private Set<Genre> genres = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "animes_authors", joinColumns = @JoinColumn(name = "anime_id"))
    private Set<AnimeAuthor> authors = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "animes_heroes", joinColumns = @JoinColumn(name = "anime_id"))
    private Set<AnimeHero> heroes = new HashSet<>();
    @ManyToMany
    @JoinTable(name = "animes_studios",
            joinColumns = @JoinColumn(name = "anime_id"),
            inverseJoinColumns = @JoinColumn(name = "studio_id"))
    @BatchSize(size = 50)
    private Set<Studio> studios = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "anime_external_ids", joinColumns = @JoinColumn(name = "anime_id"))
    @MapKeyColumn(name = "source")
    @Column(name = "external_id")
    private Map<String, String> externalIds = new HashMap<>();

    /** The most episodes a user can mark as watched. */
    public int getWatchableEpisodes() {
        // A finished title whose episode count nobody has filled in yet.
        boolean unknown = releasedEpisodes == 0 && status == ReleaseStatus.FINISHED;
        return unknown ? MAX_EPISODES : releasedEpisodes;
    }

    public List<Genre> getSortedGenres() {
        return genres.stream().sorted(Genre.BY_LABEL).toList();
    }

    public boolean isFinished() {
        return status == ReleaseStatus.FINISHED;
    }

    /** Whether there is anything to watch and rate already. */
    public boolean isOut() {
        return status != ReleaseStatus.ANNOUNCED && getWatchableEpisodes() > 0;
    }

    @Getter
    @RequiredArgsConstructor
    public enum ReleaseStatus {
        ANNOUNCED("Анонс"),
        AIRING("Выходит"),
        FINISHED("Вышло целиком");

        private final String label;
    }

    @Getter
    @RequiredArgsConstructor
    public enum Kind {
        TV("Сериал"),
        MOVIE("Фильм"),
        ONA("Веб-сериал"),
        OVA("OVA"),
        SPECIAL("Спецвыпуск");

        private final String label;
    }

    @Getter
    @RequiredArgsConstructor
    public enum ReleaseSeason {
        WINTER("зима"),
        SPRING("весна"),
        SUMMER("лето"),
        FALL("осень");

        private final String label;
    }
}
