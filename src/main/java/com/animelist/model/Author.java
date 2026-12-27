package com.animelist.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "authors")
public class Author extends NamedEntity {
    private String description;
    /** Chosen by an administrator. Null means the most frequent job. */
    @Enumerated(EnumType.STRING)
    private AnimeAuthor.Job mainJob;
    private PartialDate birthDate;
    private PartialDate deathDate;
    private Integer activeFrom;
    private Integer activeTo;
}
