package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;

import com.animelist.lib.Palette;
import com.animelist.lib.PaletteTheme;
import com.animelist.lib.Palettes;
import com.animelist.model.Look;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PaletteThemeTests {
    private static final double READABLE = 4.5;
    private static final double NOTICEABLE = 3;

    @Test
    void bookIsComplete() {
        assertThat(Palettes.ALL).hasSize(348);
        for (int i = 0; i < Palettes.ALL.size(); i++) {
            Palette palette = Palettes.ALL.get(i);
            assertThat(palette.number()).isEqualTo(i + 1);
            assertThat(palette.colours()).hasSize(i < 120 ? 2 : i < 240 ? 3 : 4)
                    .allSatisfy(colour -> assertThat(colour.hex()).matches("#[0-9a-f]{6}"));
        }
        for (Look look : Look.values()) {
            assertThat(Palettes.exists(look.getPalette())).isTrue();
        }
    }

    @Test
    void textIsReadableInEveryPalette() {
        for (Palette palette : Palettes.ALL) {
            for (boolean dark : new boolean[] {false, true}) {
                Map<String, String> colours = PaletteTheme.variables(palette, dark);
                for (String text : List.of("ink", "muted", "bad", "good")) {
                    check(palette, dark, text, "bg", colours, READABLE);
                    check(palette, dark, text, "surface", colours, READABLE);
                }
                for (int i = 1; i <= 4; i++) {
                    check(palette, dark, "on" + i, "c" + i, colours, READABLE);
                }
                check(palette, dark, "accent", "bg", colours, NOTICEABLE);
            }
        }
    }

    private void check(Palette palette, boolean dark, String text, String behind,
                       Map<String, String> colours, double enough) {
        assertThat(PaletteTheme.contrast(colours.get(text), colours.get(behind)))
                .as("palette %d, dark %s, %s on %s", palette.number(), dark, text, behind)
                .isGreaterThanOrEqualTo(enough);
    }
}
