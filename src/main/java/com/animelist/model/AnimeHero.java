package com.animelist.model;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;

/**
 * How important a character is in a particular title.
 */
@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class AnimeHero {
    @ManyToOne
    @JoinColumn(name = "hero_id")
    private Hero hero;
    @Enumerated(EnumType.STRING)
    private HeroRole role;

    /** The most important first. */
    @Getter
    @RequiredArgsConstructor
    public enum HeroRole {
        MAIN("Главный герой", "Главные герои"),
        SECONDARY("Второстепенный герой", "Второстепенные герои"),
        BACKGROUND("Персонаж второго плана", "Персонажи второго плана"),
        EPISODIC("Эпизодический персонаж", "Эпизодические персонажи");

        private final String label;
        private final String plural;
    }
}
