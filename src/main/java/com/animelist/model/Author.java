package com.animelist.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "authors")
public class Author extends NamedEntity {
    private String description;
    private PartialDate birthDate;
    private PartialDate deathDate;
    private Integer activeFrom;
    private Integer activeTo;
}
