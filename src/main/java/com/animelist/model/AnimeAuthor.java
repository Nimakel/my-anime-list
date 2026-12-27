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
 * What an author did on a particular title.
 */
@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class AnimeAuthor {
    @ManyToOne
    @JoinColumn(name = "author_id")
    private Author author;
    @Enumerated(EnumType.STRING)
    private Job job;

    @Getter
    @RequiredArgsConstructor
    public enum Job {
        ORIGINAL_CREATOR("Автор оригинала"),
        DIRECTOR("Режиссёр"),
        SCREENWRITER("Сценарий"),
        STORYBOARD_ARTIST("Раскадровка"),
        CHARACTER_DESIGNER("Дизайн персонажей"),
        COMPOSER("Музыка");

        private final String label;
    }
}
