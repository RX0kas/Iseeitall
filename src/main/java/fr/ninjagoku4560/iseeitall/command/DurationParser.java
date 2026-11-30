package fr.ninjagoku4560.iseeitall.command;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses durations such as "30s", "15m", "2h", "7d", "1w" or combined "1d12h" into milliseconds. */
public final class DurationParser {
    private static final Pattern FULL = Pattern.compile("(\\d+[smhdw])+");
    private static final Pattern PART = Pattern.compile("(\\d+)([smhdw])");

    private DurationParser() {}

    public static long parseMillis(String input) {
        String text = input.toLowerCase();
        if (!FULL.matcher(text).matches()) {
            throw new IllegalArgumentException("Invalid duration \"" + input + "\", use for example 30m, 2h, 7d or 1d12h");
        }
        long total = 0;
        Matcher matcher = PART.matcher(text);
        while (matcher.find()) {
            long value = Long.parseLong(matcher.group(1));
            long unit = switch (matcher.group(2)) {
                case "s" -> 1_000L;
                case "m" -> 60_000L;
                case "h" -> 3_600_000L;
                case "d" -> 86_400_000L;
                case "w" -> 604_800_000L;
                default -> throw new IllegalStateException();
            };
            total = Math.addExact(total, Math.multiplyExact(value, unit));
        }
        return total;
    }

    /** Short "time ago" text: 45s, 12m, 3h, 5d. */
    public static String formatAgo(long millis) {
        long seconds = Math.max(0, millis / 1000);
        if (seconds < 60) return seconds + "s";
        if (seconds < 3600) return seconds / 60 + "m";
        if (seconds < 86400) return seconds / 3600 + "h";
        return seconds / 86400 + "d";
    }
}
