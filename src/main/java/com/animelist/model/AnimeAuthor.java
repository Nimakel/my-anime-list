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
        ORIGINAL_CREATOR("Автор оригинала", "Автор оригинала"),
        DIRECTOR("Режиссёр", "Режиссёр"),
        SCREENWRITER("Сценарий", "Сценарист"),
        STORYBOARD_ARTIST("Раскадровка", "Раскадровщик"),
        EPISODE_DIRECTOR("Режиссёр серии", "Режиссёр серий"),
        CHARACTER_DESIGNER("Дизайн персонажей", "Дизайнер персонажей"),
        COMPOSER("Музыка", "Композитор"),
        VOICE_ACTOR("Озвучка", "Сэйю");

        private final String label;
        /** What a person with this job is called. */
        private final String profession;
    }
}
