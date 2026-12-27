package com.animelist.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.Instant;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

/**
 * An entry of a user's personal list. The score is stored in {@link Rating}.
 */
@Entity
@Getter
@Setter
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anime_id")
    private Anime anime;
    @Enumerated(EnumType.STRING)
    private ListStatus status;
    private int episodesWatched;
    private String note;
    private boolean notePublic;
    @UpdateTimestamp
    private Instant changesDate;

    @Getter
    @RequiredArgsConstructor
    public enum ListStatus {
        WATCHING("Смотрю сейчас"),
        PLANNED("Запланировано"),
        ON_HOLD("Отложено"),
        COMPLETED("Просмотрено"),
        DROPPED("Брошено");

        private final String label;
    }
}
