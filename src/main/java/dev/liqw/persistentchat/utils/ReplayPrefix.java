package dev.liqw.persistentchat.utils;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

public final class ReplayPrefix {
    private static final ZoneOffset GMT_PLUS_7 = ZoneOffset.ofHours(7);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM").withZone(GMT_PLUS_7);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss").withZone(GMT_PLUS_7);
    // Styled Chat is configured to start live lines with "[HH:mm:ss] "; avoid printing the time twice.
    private static final Pattern LEADING_TIME = Pattern.compile("^\\[\\d{2}:\\d{2}:\\d{2}] ");

    private ReplayPrefix() {}

    public static String format(String text, Long recordedAt) {
        if (recordedAt == null) return "[Lịch sử] " + text;
        Instant at = Instant.ofEpochMilli(recordedAt);
        if (LEADING_TIME.matcher(text).find()) return "[Lịch sử " + DATE.format(at) + "] " + text;
        return "[Lịch sử " + DATE_TIME.format(at) + "] " + text;
    }
}
