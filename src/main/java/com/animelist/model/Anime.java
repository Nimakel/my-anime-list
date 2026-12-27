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
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

/**
 * One season with its own page, ratings, reviews and comments.
 * Seasons of the same anime are linked by {@link Series}.
 */
@Entity
@Getter
@Setter
@Table(name = "animes")
public class Anime {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String titleOriginal;
    private String description;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "series_id")
    private Series series;
    private Integer seriesPosition;
    @Enumerated(EnumType.STRING)
    private ReleaseStatus status;
    private Integer totalEpisodes;
    private int releasedEpisodes;
    private Integer episodeMinutes;
    private LocalDate releasedOn;
    @ElementCollection
    @CollectionTable(name = "animes_authors", joinColumns = @JoinColumn(name = "anime_id"))
    private Set<AnimeAuthor> authors = new HashSet<>();
    @ManyToMany
    @JoinTable(name = "animes_studios",
            joinColumns = @JoinColumn(name = "anime_id"),
            inverseJoinColumns = @JoinColumn(name = "studio_id"))
    private Set<Studio> studios = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "anime_external_ids", joinColumns = @JoinColumn(name = "anime_id"))
    @MapKeyColumn(name = "source")
    @Column(name = "external_id")
    private Map<String, String> externalIds = new HashMap<>();

    public enum ReleaseStatus {
        ANNOUNCED, AIRING, FINISHED
    }
}
