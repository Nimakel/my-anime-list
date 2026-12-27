package com.animelist.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * A layout of the whole site. Each has its own style sheet: css/guide.css and css/shelves.css.
 */
@Getter
@RequiredArgsConstructor
public enum Look {
    GUIDE("Справочник", "Плотные списки, всё важное сразу на виду", "guide", 227, false),
    SHELVES("Полки", "Крупные обложки рядами, как в онлайн-кинотеатре", "shelves", 289, true);

    public static final Look DEFAULT = GUIDE;

    private final String label;
    private final String explanation;
    private final String styleSheet;
    /** Colours for those who have not chosen their own. */
    private final int palette;
    private final boolean dark;
}
