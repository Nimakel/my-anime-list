package com.animelist.model;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Genre {
    ACTION("Экшен"),
    ADVENTURE("Приключения"),
    COMEDY("Комедия"),
    DRAMA("Драма"),
    ECCHI("Этти"),
    FANTASY("Фэнтези"),
    HAREM("Гарем"),
    HENTAI("Хентай"),
    HISTORICAL("Исторический"),
    HORROR("Ужасы"),
    ISEKAI("Исекай"),
    MAGICAL_GIRL("Махо-сёдзё"),
    MARTIAL_ARTS("Боевые искусства"),
    MECHA("Меха"),
    MILITARY("Военный"),
    MUSIC("Музыка"),
    MYSTERY("Детектив"),
    PSYCHOLOGICAL("Психология"),
    ROMANCE("Романтика"),
    SCHOOL("Школа"),
    SCI_FI("Фантастика"),
    SLICE_OF_LIFE("Повседневность"),
    SPORTS("Спорт"),
    SUPERNATURAL("Мистика"),
    THRILLER("Триллер");

    public static final Comparator<Genre> BY_LABEL = Comparator.comparing(Genre::getLabel);
    /** In alphabetical order, for lists on pages. */
    public static final List<Genre> ALL = Arrays.stream(values()).sorted(BY_LABEL).toList();

    private final String label;
}
