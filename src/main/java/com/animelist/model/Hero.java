package com.animelist.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

/**
 * A character, one record for all titles they appear in.
 */
@Entity
@Getter
@Setter
@Table(name = "heroes")
public class Hero extends NamedEntity {
    private String description;
    /** A spoiler. Null means nobody has filled it in. */
    @Enumerated(EnumType.STRING)
    private LifeStatus lifeStatus;

    @Getter
    @RequiredArgsConstructor
    public enum LifeStatus {
        ALIVE("Жив"),
        DEAD("Мёртв"),
        UNKNOWN("Неизвестно");

        private final String label;
    }
}
