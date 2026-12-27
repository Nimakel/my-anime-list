package com.animelist.lib;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Recognises one Japanese name in different spellings: Polivanov or Hepburn, Cyrillic or
 * Latin, given name or surname first, with a typo. "Итачи Учиха" and "Uchiha Itachi" match.
 */
public final class NameMatcher {
    public static final int NO_MATCH = 100;
    private static final Map<Character, String> LATIN = Map.ofEntries(
            Map.entry('а', "a"), Map.entry('б', "b"), Map.entry('в', "w"), Map.entry('г', "g"),
            Map.entry('д', "d"), Map.entry('е', "e"), Map.entry('ё', "o"), Map.entry('ж', "z"),
            Map.entry('з', "z"), Map.entry('и', "i"), Map.entry('й', "i"), Map.entry('к', "k"),
            Map.entry('л', "r"), Map.entry('м', "m"), Map.entry('н', "n"), Map.entry('о', "o"),
            Map.entry('п', "p"), Map.entry('р', "r"), Map.entry('с', "s"), Map.entry('т', "t"),
            Map.entry('у', "u"), Map.entry('ф', "h"), Map.entry('х', "h"), Map.entry('ц', "t"),
            Map.entry('ч', "t"), Map.entry('ш', "s"), Map.entry('щ', "s"), Map.entry('ъ', ""),
            Map.entry('ы', "i"), Map.entry('ь', ""), Map.entry('э', "e"), Map.entry('ю', "u"),
            Map.entry('я', "a"));
    private static final String[][] SOUNDS = {{"sh", "s"}, {"ch", "t"}, {"ts", "t"}, {"dz", "z"},
            {"j", "z"}, {"y", ""}, {"l", "r"}, {"v", "w"}, {"f", "h"}, {"ou", "o"},
            {"mb", "nb"}, {"mp", "np"}};
    private static final String LEGAL_WORDS =
            "(?U)\\b(studios?|студия|inc|co|ltd|corp|llc)\\b\\.?";

    private NameMatcher() {
    }

    public static boolean isSimilar(String a, String b) {
        return isClose(String.join(" ", key(a)), String.join(" ", key(b)));
    }

    /** 0 for the same name, 1 for a name with words starting like the query, 2 for a typo. */
    public static int rank(String query, String name) {
        List<String> typed = key(query);
        List<String> words = key(name);
        if (typed.equals(words)) {
            return 0;
        }
        if (typed.stream().allMatch(part -> words.stream().anyMatch(w -> w.startsWith(part)))) {
            return 1;
        }
        return typed.stream().allMatch(part -> words.stream().anyMatch(w -> isClose(w, part)))
                ? 2 : NO_MATCH;
    }

    /** How the text sounds, without spaces and punctuation: "РеЗеро" and "Re:Zero" are equal. */
    public static String sound(String text) {
        return simplify(text.toLowerCase(Locale.ROOT)).replaceAll("[^\\p{L}\\p{N}]+", "");
    }

    static List<String> key(String name) {
        String text = name.toLowerCase(Locale.ROOT);
        String withoutLegalWords = text.replaceAll(LEGAL_WORDS, " ");
        if (!withoutLegalWords.isBlank()) {
            text = withoutLegalWords;
        }
        List<String> words = Arrays.stream(simplify(text).split("[^\\p{L}\\p{N}]+"))
                .filter(word -> !word.isEmpty()).sorted().toList();
        return words.isEmpty() ? List.of(name.strip()) : words;
    }

    private static String simplify(String name) {
        String text = name.replace("дж", "z").replace("дз", "z").chars()
                .mapToObj(c -> LATIN.getOrDefault((char) c, String.valueOf((char) c)))
                .collect(Collectors.joining());
        text = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        for (String[] sound : SOUNDS) {
            text = text.replace(sound[0], sound[1]);
        }
        return text.replaceAll("(\\p{L})\\1+", "$1");
    }

    private static boolean isClose(String a, String b) {
        int length = Math.min(a.length(), b.length());
        int allowed = length < 5 ? 0 : length < 9 ? 1 : 2;
        return a.equals(b) || Math.abs(a.length() - b.length()) <= allowed
                && distance(a, b) <= allowed;
    }

    /** Levenshtein distance. */
    private static int distance(String a, String b) {
        int[] previous = new int[b.length() + 1];
        Arrays.setAll(previous, i -> i);
        for (int i = 1; i <= a.length(); i++) {
            int[] current = new int[b.length() + 1];
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int replaced = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                current[j] = Math.min(replaced, Math.min(previous[j], current[j - 1]) + 1);
            }
            previous = current;
        }
        return previous[b.length()];
    }
}
