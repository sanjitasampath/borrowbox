package borrowbox.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Date and time formatting and parsing helpers using Java Time API.
 */
public final class DateUtils {
    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    public static final DateTimeFormatter DISPLAY_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter ISO_DATETIME = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private DateUtils() {}

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(DISPLAY_DATE);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DISPLAY_DATETIME);
    }

    public static String toStorageDate(LocalDate date) {
        return date == null ? "" : date.format(ISO_DATE);
    }

    public static String toStorageDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "" : dateTime.format(ISO_DATETIME);
    }

    public static LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDate.parse(text.trim(), ISO_DATE);
        } catch (Exception e) {
            return null;
        }
    }

    public static LocalDateTime parseDateTime(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return LocalDateTime.parse(text.trim(), ISO_DATETIME);
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }

    public static long daysBetween(LocalDate start, LocalDate end) {
        if (start == null || end == null) return 0;
        return ChronoUnit.DAYS.between(start, end);
    }

    public static String formatRelativeDue(LocalDate dueDate) {
        if (dueDate == null) return "-";
        long days = ChronoUnit.DAYS.between(LocalDate.now(), dueDate);
        if (days < 0) {
            long overdue = Math.abs(days);
            return overdue == 1 ? "Overdue by 1 day" : "Overdue by " + overdue + " days";
        }
        if (days == 0) return "Due today";
        if (days == 1) return "Due tomorrow";
        return days + " days left";
    }
}
