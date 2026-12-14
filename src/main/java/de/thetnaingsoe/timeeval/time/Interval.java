package de.thetnaingsoe.timeeval.time;

/**
 * A time range within one day, in minutes after midnight. Example: 08:00-12:00 is {@code new Interval(480, 720)}.
 *
 * <p>The start minute is included, the end minute is not. So 08:00-12:00 and 12:00-13:00 touch
 * but do not overlap, and the duration is simply {@code end - start}.
 */
public record Interval(int start, int end) {

    public static final int MINUTES_PER_DAY = 24 * 60;

    public Interval {
        if (start < 0 || end > MINUTES_PER_DAY || start >= end) {
            throw new IllegalArgumentException(
                    "Invalid interval: start=" + start + ", end=" + end + " (need 0 <= start < end <= 1440)");
        }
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
}
