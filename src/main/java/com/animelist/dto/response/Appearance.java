package com.animelist.dto.response;

import com.animelist.lib.Palette;
import com.animelist.model.Look;

/**
 * How one user sees the site.
 *
 * @param own whether the user has chosen colours instead of the look's own
 */
public record Appearance(Look look, Palette palette, boolean dark, boolean own) {
    /** Address of the style sheet with the colours. */
    public String colours() {
        return "/css/palette/" + palette.number() + (dark ? "-dark" : "-light") + ".css";
    }

    public boolean shelves() {
        return look == Look.SHELVES;
    }
}
