package de.thetnaingsoe.timeeval.input;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import de.thetnaingsoe.timeeval.time.Interval;
import de.thetnaingsoe.timeeval.time.TimeSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reads attendance and day information from a YAML file (JSON works too, because JSON is valid YAML).
 *
 * <p>Two steps: Jackson reads the file into the plain records at the bottom of this class
 * (everything as text, exactly as written), then {@link #toDays} checks the values and builds {@link Day}s.
 * Jackson also rejects unknown fields, so a typo such as "expectedMinute" fails instead of being ignored.
 */
public final class InputLoader {

    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory());

    private InputLoader() {
    }

    public static List<Day> load(Path file) throws IOException {
        return parse(Files.readString(file));
    }

    /** Returns one Day per entry in "days", sorted by date. */
    public static List<Day> parse(String yaml) throws IOException {
        return toDays(YAML.readValue(yaml, InputFile.class));
    }

    private static List<Day> toDays(InputFile file) {
        if (file.days() == null || file.days().isEmpty()) {
            throw new IllegalArgumentException("Input error: the input has no days");
        }

        // 1. Group the attendance intervals by date. TreeMap keeps dates sorted, so errors are reported in date order.
        Map<LocalDate, List<Interval>> attendanceByDate = new TreeMap<>();
        if (file.attendance() != null) {
            for (AttendanceEntry entry : file.attendance()) {
                LocalDate date = parseDate(entry.date());
                attendanceByDate.computeIfAbsent(date, d -> new ArrayList<>())
                        .add(parseInterval(date, entry.start(), entry.end()));
            }
        }

        // 2. Build one Day per day entry and give it that date's attendance.
        Map<LocalDate, Day> days = new TreeMap<>();
        for (DayEntry entry : file.days()) {
            LocalDate date = parseDate(entry.date());
            Day day = toDay(date, entry, attendanceByDate.getOrDefault(date, List.of()));
            if (days.put(date, day) != null) {
                throw error(date, "this date appears twice in days");
            }
        }

        // 3. Attendance must belong to a day we know about (decision 4 in CLAUDE.md).
        for (LocalDate date : attendanceByDate.keySet()) {
            if (!days.containsKey(date)) {
                throw error(date, "there is attendance but no day information for this date");
            }
        }
        return List.copyOf(days.values());
    }

    private static Day toDay(LocalDate date, DayEntry entry, List<Interval> attendance) {
        // The weekday is optional. If given, it must match the date (decision 4 in CLAUDE.md).
        if (entry.weekday() != null) {
            DayOfWeek given = parseWeekday(date, entry.weekday());
            if (given != date.getDayOfWeek()) {
                throw error(date, "weekday is " + given + " but the date is a " + date.getDayOfWeek());
            }
        }

        // Required, so a forgotten value is an error instead of a silent 0 (decision 1 in CLAUDE.md).
        if (entry.expectedMinutes() == null) {
            throw error(date, "expectedMinutes is missing (use 0 on days off)");
        }
        int expectedMinutes = entry.expectedMinutes();
        if (expectedMinutes < 0 || expectedMinutes > Interval.MINUTES_PER_DAY) {
            throw error(date, "expectedMinutes must be between 0 and 1440, but is " + expectedMinutes);
        }

        // No window on a day off means an empty window (decision 1 in CLAUDE.md).
        TimeSet expectedWindow = entry.expectedWindow() == null
                ? TimeSet.EMPTY
                : TimeSet.of(parseInterval(date, entry.expectedWindow().start(), entry.expectedWindow().end()));

        boolean holiday = Boolean.TRUE.equals(entry.holiday()); // missing means "not a holiday"
        return new Day(date, holiday, expectedMinutes, expectedWindow, new TimeSet(attendance));
    }

    private static LocalDate parseDate(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Input error: an entry has no date");
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Input error: invalid date '" + text + "', expected YYYY-MM-DD");
        }
    }

    private static DayOfWeek parseWeekday(LocalDate date, String text) {
        try {
            return DayOfWeek.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw error(date, "unknown weekday '" + text + "', expected a name such as MONDAY");
        }
    }

    private static Interval parseInterval(LocalDate date, String start, String end) {
        try {
            return Interval.of(start, end);
        } catch (IllegalArgumentException e) {
            throw error(date, e.getMessage()); // same message, plus the date
        }
    }

    private static IllegalArgumentException error(LocalDate date, String message) {
        return new IllegalArgumentException("Input error on " + date + ": " + message);
    }

    // --- The file's shape, exactly as written. All values are text or wrappers, so missing ones arrive as null. ---

    record InputFile(List<DayEntry> days, List<AttendanceEntry> attendance) {
    }

    record DayEntry(String date, String weekday, Boolean holiday, Integer expectedMinutes, WindowEntry expectedWindow) {
    }

    record WindowEntry(String start, String end) {
    }

    record AttendanceEntry(String date, String start, String end) {
    }
}
