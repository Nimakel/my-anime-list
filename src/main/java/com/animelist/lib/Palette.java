package com.animelist.lib;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * A colour combination from the book of Sanzo Wada.
 *
 * @param number the number of the combination in the book, starts with 1
 */
public record Palette(int number, List<Colour> colours) {
    public record Colour(String name, String hex) {
    }

    public String names() {
        return colours.stream().map(Colour::name).collect(Collectors.joining(", "));
    }

    /** A CSS image with the colours side by side. */
    public String strip() {
        double width = 100.0 / colours.size();
        return IntStream.range(0, colours.size())
                .mapToObj(i -> "%s %d%% %d%%".formatted(colours.get(i).hex(),
                        Math.round(i * width), Math.round((i + 1) * width)))
                .collect(Collectors.joining(", ", "linear-gradient(90deg, ", ")"));
    }
}
