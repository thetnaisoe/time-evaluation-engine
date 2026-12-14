package de.thetnaingsoe.timeeval.time;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A time range within one day, in minutes after midnight. Example: 08:00-12:00 is {@code new Interval(480, 720)}.
 *
 * <p>The start minute is included, the end minute is not. So 08:00-12:00 and 12:00-13:00 touch
 * but do not overlap, and the duration is simply {@code end - start}.
 */
public record Interval(int start, int end) {

    public static final int MINUTES_PER_DAY = 24 * 60;

    // "HH:mm": hours 1 or 2 digits, minutes exactly 2 digits (00-59). The hour range is checked by the constructor.
    private static final Pattern TIME = Pattern.compile("(\\d{1,2}):([0-5]\\d)");

    public Interval {
        if (start < 0 || end > MINUTES_PER_DAY || start >= end) {
            throw new IllegalArgumentException(
                    "Invalid interval: start=" + start + ", end=" + end + " (need 0 <= start < end <= 1440)");
        }
    }

    /** Builds an interval from "HH:mm" times, e.g. {@code of("08:00", "12:00")}. "24:00" means the end of the day. */
    public static Interval of(String start, String end) {
        return new Interval(parseTime(start), parseTime(end));
    }

    public int duration() {
        return end - start;
    }

    /** Prints as "08:00-12:00", so test failures and traces are easy to read. */
    @Override
    public String toString() {
        return format(start) + "-" + format(end);
    }

    private static String format(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    /** Reads an "HH:mm" time as minutes after midnight, e.g. "08:30" is 510. "24:00" (1440) is the end of the day. */
    public static int parseTime(String text) {
        Matcher match = TIME.matcher(text == null ? "" : text.trim());
        if (!match.matches()) {
            throw new IllegalArgumentException("Invalid time '" + text + "', expected HH:mm such as 08:00");
        }
        int minutes = Integer.parseInt(match.group(1)) * 60 + Integer.parseInt(match.group(2));
        if (minutes > MINUTES_PER_DAY) {
            throw new IllegalArgumentException("Invalid time '" + text + "', the latest time is 24:00");
        }
        return minutes;
    }
}
