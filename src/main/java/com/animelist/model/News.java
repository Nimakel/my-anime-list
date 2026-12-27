package com.animelist.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

/**
 * An article of the site's blog and the people and studios it is about.
 */
@Entity
@Getter
@Setter
@Table(name = "news")
public class News implements Illustrated {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String text;
    private Long imageId;
    /** Null for a draft, which only administrators see. */
    private Instant publishedAt;
    @ManyToMany
    @JoinTable(name = "news_people",
            joinColumns = @JoinColumn(name = "news_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    private Set<Author> people = new HashSet<>();
    @ManyToMany
    @JoinTable(name = "news_studios",
            joinColumns = @JoinColumn(name = "news_id"),
            inverseJoinColumns = @JoinColumn(name = "studio_id"))
    private Set<Studio> studios = new HashSet<>();
}
