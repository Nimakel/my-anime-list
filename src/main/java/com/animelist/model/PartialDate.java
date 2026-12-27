package com.animelist.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A date known up to a day, a month or a year. Month and day are null when unknown.
 */
public record PartialDate(int year, Integer month, Integer day) {
    private static final Pattern TYPED =
            Pattern.compile("(?:(?:(\\d{1,2})\\.)?(\\d{1,2})\\.)?(\\d{4})");
    private static final Locale RUSSIAN = Locale.of("ru");

    public PartialDate {
        LocalDate.of(year, month == null ? 1 : month, day == null ? 1 : day);
    }

    /** Reads "28.11.1984", "11.1984" or "1984". */
    public static PartialDate parse(String text) {
        Matcher parts = TYPED.matcher(text.strip());
        if (!parts.matches()) {
            throw new DateTimeException("Unknown date format: " + text);
        }
        return new PartialDate(Integer.parseInt(parts.group(3)),
                number(parts.group(2)), number(parts.group(1)));
    }

    /** The same form that {@link #parse} reads. */
    public String typed() {
        return (day == null ? "" : "%02d.".formatted(day))
                + (month == null ? "" : "%02d.".formatted(month)) + "%04d".formatted(year);
    }

    /** "28 ноября 1984", "ноябрь 1984" or "1984". */
    public String label() {
        if (month == null) {
            return String.valueOf(year);
        }
        return day == null
                ? YearMonth.of(year, month).format(DateTimeFormatter.ofPattern("LLLL y", RUSSIAN))
                : LocalDate.of(year, month, day)
                        .format(DateTimeFormatter.ofPattern("d MMMM y", RUSSIAN));
    }

    /** False when a part unknown in one of the dates makes the order unclear. */
    public boolean isDefinitelyBefore(PartialDate other) {
        String a = iso();
        String b = other.iso();
        int known = Math.min(a.length(), b.length());
        return a.substring(0, known).compareTo(b.substring(0, known)) < 0;
    }

    private String iso() {
        return "%04d".formatted(year) + (month == null ? "" : "-%02d".formatted(month))
                + (day == null ? "" : "-%02d".formatted(day));
    }

    private static Integer number(String digits) {
        return digits == null ? null : Integer.valueOf(digits);
    }

    @Converter(autoApply = true)
    public static class ToColumn implements AttributeConverter<PartialDate, String> {
        @Override
        public String convertToDatabaseColumn(PartialDate date) {
            return date == null ? null : date.iso();
        }

        @Override
        public PartialDate convertToEntityAttribute(String column) {
            if (column == null) {
                return null;
            }
            String[] parts = column.split("-");
            return new PartialDate(Integer.parseInt(parts[0]),
                    parts.length > 1 ? Integer.valueOf(parts[1]) : null,
                    parts.length > 2 ? Integer.valueOf(parts[2]) : null);
        }
    }
}
