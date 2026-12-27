package com.animelist.lib;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns two, three or four colours into all colours of the site. Whatever the palette,
 * text keeps a contrast of at least 4.5 to 1 with what is behind it.
 */
public final class PaletteTheme {
    private static final double TEXT = 4.6;
    /** Borders and other parts that only have to be noticed. */
    private static final double CONTROL = 3.1;
    private static final Rgb BLACK = new Rgb(0, 0, 0);
    private static final Rgb WHITE = new Rgb(255, 255, 255);

    private PaletteTheme() {
    }

    /** Names of CSS variables without the dashes, with their values. */
    public static Map<String, String> variables(Palette palette, boolean dark) {
        List<Rgb> colours = palette.colours().stream().map(c -> Rgb.parse(c.hex())).toList();
        Rgb lightest = colours.stream().max(Comparator.comparing(Rgb::luminance)).orElseThrow();
        Rgb darkest = colours.stream().min(Comparator.comparing(Rgb::luminance)).orElseThrow();
        Rgb deep = darkest.mix(BLACK, darkest.luminance() > .05 ? .82 : .55);
        Rgb pale = lightest.mix(WHITE, lightest.luminance() > .7 ? .45 : .8);
        Rgb page = dark ? darkest.mix(BLACK, .6).push(WHITE, BLACK, 14.5) : pale;
        Rgb ink = dark ? lightest.mix(WHITE, .82) : deep.push(page, BLACK, 11);

        // The brightest colour leads, the one that differs most from it supports.
        Rgb lead = colours.stream().max(Comparator.comparing(Rgb::saturation)).orElseThrow();
        List<Rgb> rest = new ArrayList<>(colours);
        rest.remove(lead);
        rest.sort(Comparator.comparing(lead::contrast).reversed());
        Rgb second = rest.getFirst();
        Rgb third = rest.size() > 1 ? rest.get(1) : lead.mix(second, .5);
        Rgb fourth = rest.size() > 2 ? rest.get(2) : lead.mix(page, .55);

        Rgb surface = page.mix(dark ? WHITE : lead, dark ? .07 : .1);
        Rgb darkText = deep.push(WHITE, BLACK, 14);
        Rgb lightText = lightest.mix(WHITE, .9);
        Map<String, Rgb> result = new LinkedHashMap<>();
        result.put("bg", page);
        result.put("ink", ink);
        result.put("surface", surface);
        result.put("muted", ink.mix(page, .38).push(surface, ink, TEXT));
        result.put("line", ink.mix(page, .8));
        result.put("accent", lead.push(page, ink, CONTROL));
        result.put("bad", Rgb.parse(dark ? "#ff9187" : "#b0232f").push(surface, ink, TEXT));
        result.put("good", Rgb.parse(dark ? "#7fd6a1" : "#1d6b3d").push(surface, ink, TEXT));
        int number = 1;
        for (Rgb colour : List.of(lead, second, third, fourth)) {
            result.put("c" + number, colour);
            result.put("on" + number, colour.text(darkText, lightText));
            number++;
        }
        return result.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                entry -> entry.getValue().hex(), (a, b) -> a, LinkedHashMap::new));
    }

    public static String css(Palette palette, boolean dark) {
        return variables(palette, dark).entrySet().stream()
                .map(entry -> "    --" + entry.getKey() + ": " + entry.getValue() + ";\n")
                .collect(Collectors.joining("", ":root {\n    color-scheme: "
                        + (dark ? "dark" : "light") + ";\n    --strip: " + palette.strip()
                        + ";\n", "}\n"));
    }

    /** From 1 for equal colours to 21 for black on white. */
    public static double contrast(String first, String second) {
        return Rgb.parse(first).contrast(Rgb.parse(second));
    }

    private record Rgb(int red, int green, int blue) {
        static Rgb parse(String hex) {
            int value = Integer.parseInt(hex.substring(1), 16);
            return new Rgb(value >> 16, value >> 8 & 255, value & 255);
        }

        String hex() {
            return "#%02x%02x%02x".formatted(red, green, blue);
        }

        Rgb mix(Rgb other, double part) {
            return new Rgb(mix(red, other.red, part), mix(green, other.green, part),
                    mix(blue, other.blue, part));
        }

        /** Moves towards the target until the contrast with what is behind is enough. */
        Rgb push(Rgb behind, Rgb target, double enough) {
            Rgb result = this;
            for (int step = 1; step <= 20 && result.contrast(behind) < enough; step++) {
                result = mix(target, step / 20.0);
            }
            return result;
        }

        /** The better of the two for text on this colour, or plain black or white. */
        Rgb text(Rgb dark, Rgb light) {
            Rgb better = contrast(dark) >= contrast(light) ? dark : light;
            if (contrast(better) >= TEXT) {
                return better;
            }
            return contrast(BLACK) > contrast(WHITE) ? BLACK : WHITE;
        }

        double contrast(Rgb other) {
            double lighter = Math.max(luminance(), other.luminance());
            double darker = Math.min(luminance(), other.luminance());
            return (lighter + .05) / (darker + .05);
        }

        /** Relative luminance as WCAG defines it. */
        double luminance() {
            return .2126 * linear(red) + .7152 * linear(green) + .0722 * linear(blue);
        }

        int saturation() {
            return Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue));
        }

        private static int mix(int from, int to, double part) {
            return (int) Math.round(from + (to - from) * part);
        }

        private static double linear(int channel) {
            double value = channel / 255.0;
            return value <= .03928 ? value / 12.92 : Math.pow((value + .055) / 1.055, 2.4);
        }
    }
}
