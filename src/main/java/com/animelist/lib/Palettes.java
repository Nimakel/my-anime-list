package com.animelist.lib;

import org.springframework.core.io.ClassPathResource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * All combinations of the book, read once from palettes.txt.
 */
public final class Palettes {
    public static final List<Palette> ALL = read();

    private Palettes() {
    }

    public static boolean exists(int number) {
        return number >= 1 && number <= ALL.size();
    }

    public static Palette get(int number) {
        return ALL.get(number - 1);
    }

    private static List<Palette> read() {
        try {
            return new ClassPathResource("palettes.txt")
                    .getContentAsString(StandardCharsets.UTF_8).lines()
                    .filter(line -> !line.startsWith("#")).map(Palettes::parse).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Can't read palettes", e);
        }
    }

    private static Palette parse(String line) {
        String[] parts = line.split("\\|");
        return new Palette(Integer.parseInt(parts[0]), Arrays.stream(parts).skip(1)
                .map(colour -> colour.split("="))
                .map(colour -> new Palette.Colour(colour[0], colour[1])).toList());
    }
}
