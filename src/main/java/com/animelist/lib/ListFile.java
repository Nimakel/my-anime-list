package com.animelist.lib;

import com.animelist.exception.ListFileException;
import com.animelist.model.Order.ListStatus;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.zip.GZIPInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads a list of titles exported from Shikimori (JSON or XML) or MyAnimeList (XML, also packed
 * with gzip). Both sites number titles in the same way.
 */
public final class ListFile {
    private static final int MAX_BYTES = 30 * 1024 * 1024;
    private static final int MAX_ENTRIES = 20_000;
    private static final String UNKNOWN_FORMAT = "Не получилось прочитать файл. Нужен список аниме, "
            + "выгруженный из Shikimori (JSON или XML) или MyAnimeList (XML).";

    private ListFile() {
    }

    /**
     * One record of the file.
     *
     * @param malId    null when the file does not tell it
     * @param names    the title in every language of the file, the main one first
     * @param status   null when it is missing or unknown, see {@code problem}
     * @param score    null when there is no score
     * @param problem  why the record can't be used, otherwise null
     */
    public record Entry(Long malId, List<String> names, ListStatus status,
                        boolean rewatching, int episodes, Integer score, String note,
                        String problem) {
        public String name() {
            return names.isEmpty() ? "Без названия" : String.join(" / ", names);
        }
    }

    public static List<Entry> read(byte[] file) {
        byte[] content = unpack(file);
        String start = new String(content, 0, Math.min(content.length, 100),
                StandardCharsets.UTF_8).replace("\uFEFF", "").strip();
        List<Entry> entries;
        if (start.startsWith("<")) {
            entries = readXml(content);
        } else if (start.startsWith("[")) {
            entries = readJson(content);
        } else {
            throw new ListFileException(UNKNOWN_FORMAT);
        }
        if (entries.isEmpty()) {
            throw new ListFileException("В файле нет ни одного аниме.");
        }
        if (entries.size() > MAX_ENTRIES) {
            throw new ListFileException("В файле слишком много записей, можно до "
                    + MAX_ENTRIES + ".");
        }
        return entries;
    }

    private static byte[] unpack(byte[] file) {
        boolean packed = file.length > 2 && file[0] == (byte) 0x1f && file[1] == (byte) 0x8b;
        if (!packed) {
            return file;
        }
        try (GZIPInputStream input = new GZIPInputStream(new ByteArrayInputStream(file))) {
            byte[] content = input.readNBytes(MAX_BYTES + 1);
            if (content.length > MAX_BYTES) {
                throw new ListFileException("Файл слишком большой.");
            }
            return content;
        } catch (IOException e) {
            throw new ListFileException(UNKNOWN_FORMAT);
        }
    }

    private static List<Entry> readJson(byte[] content) {
        JsonNode root;
        try {
            root = JsonMapper.shared().readTree(content);
        } catch (JacksonException e) {
            throw new ListFileException(UNKNOWN_FORMAT);
        }
        List<Entry> entries = new ArrayList<>();
        for (JsonNode node : root) {
            UnaryOperator<String> field = name -> node.path(name).asString("");
            if (field.apply("target_type").equalsIgnoreCase("Manga")) {
                entries.add(broken(names(field.apply("target_title"),
                        field.apply("target_title_ru")), "Это манга, а не аниме."));
                continue;
            }
            entries.add(entry(field.apply("target_id"), names(field.apply("target_title"),
                            field.apply("target_title_ru")), field.apply("status"),
                    field.apply("episodes"), field.apply("score"), field.apply("text")));
        }
        return entries;
    }

    private static List<Entry> readXml(byte[] content) {
        NodeList nodes;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            // Without these a file could make the server open other files or addresses.
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(null);
            nodes = builder.parse(new ByteArrayInputStream(content))
                    .getElementsByTagName("anime");
        } catch (SAXException | IOException e) {
            throw new ListFileException(UNKNOWN_FORMAT);
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException(e);
        }
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element element = (Element) nodes.item(i);
            UnaryOperator<String> field = name -> {
                NodeList found = element.getElementsByTagName(name);
                return found.getLength() == 0 ? "" : found.item(0).getTextContent().strip();
            };
            entries.add(entry(field.apply("series_animedb_id"),
                    names(field.apply("series_title")), field.apply("my_status"),
                    field.apply("my_watched_episodes"), field.apply("my_score"),
                    field.apply("my_comments")));
        }
        return entries;
    }

    private static Entry entry(String id, List<String> names, String status, String episodes,
                               String score, String note) {
        Integer malId = number(id);
        ListStatus known = status(status);
        Integer watched = episodes.isEmpty() ? Integer.valueOf(0) : number(episodes);
        Integer points = score.isEmpty() ? Integer.valueOf(0) : number(score);
        String problem = null;
        if (names.isEmpty() && (malId == null || malId == 0)) {
            problem = "Нет ни названия, ни номера.";
        } else if (known == null) {
            problem = status.isBlank() ? "Нет статуса." : "Неизвестный статус «" + status + "».";
        } else if (watched == null) {
            problem = "Непонятное число серий «" + episodes + "».";
        } else if (points == null || points > 10) {
            problem = "Непонятная оценка «" + score + "».";
        }
        if (problem != null) {
            return broken(names, problem);
        }
        return new Entry(malId == null || malId == 0 ? null : Long.valueOf(malId), names, known,
                status.toLowerCase(Locale.ROOT).contains("rewatching"), watched, points == 0 ? null : points, note.isBlank() ? null : note.strip(), null);
    }

    private static Entry broken(List<String> names, String problem) {
        return new Entry(null, names, null, false, 0, null, null, problem);
    }

    private static List<String> names(String... names) {
        return Arrays.stream(names).map(String::strip)
                .filter(name -> !name.isEmpty()).distinct().toList();
    }

    /** Null when it is not a whole number starting from 0. */
    private static Integer number(String text) {
        return text.strip().matches("\\d{1,9}") ? Integer.valueOf(text.strip()) : null;
    }

    /** MyAnimeList sometimes writes numbers instead of words. */
    private static ListStatus status(String text) {
        return switch (text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "")) {
            case "watching", "rewatching", "1" -> ListStatus.WATCHING;
            case "completed", "2" -> ListStatus.COMPLETED;
            case "onhold", "3" -> ListStatus.ON_HOLD;
            case "dropped", "4" -> ListStatus.DROPPED;
            case "planned", "plantowatch", "6" -> ListStatus.PLANNED;
            default -> null;
        };
    }
}
