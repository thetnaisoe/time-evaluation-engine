package de.thetnaingsoe.timeeval.input;

import de.thetnaingsoe.timeeval.time.Interval;
import de.thetnaingsoe.timeeval.time.TimeSet;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputLoaderTest {

    // --- the example files ---

    @Test
    void loadsExampleA() throws IOException {
        List<Day> days = InputLoader.load(Path.of("examples/input-example-a.yaml"));

        assertEquals(List.of(10, 10, 8, 8, 6, 0, 0), hoursPerDay(days));
        assertEquals(DayOfWeek.MONDAY, days.getFirst().weekday());
        assertEquals(DayOfWeek.SUNDAY, days.getLast().weekday());

        Day monday = days.getFirst();
        assertEquals(480, monday.expectedMinutes());
        assertEquals(TimeSet.of(Interval.of("08:00", "17:00")), monday.expectedWindow());

        Day saturday = days.get(5);
        assertEquals(0, saturday.expectedMinutes());
        assertEquals(TimeSet.EMPTY, saturday.expectedWindow());
    }

    @Test
    void loadsExampleB() throws IOException {
        List<Day> days = InputLoader.load(Path.of("examples/input-example-b.yaml"));
        assertEquals(List.of(9, 9, 8, 8, 8, 4, 0), hoursPerDay(days));
    }

    // --- reading values ---

    @Test
    void collectsSeveralIntervalsPerDay() throws IOException {
        Day day = InputLoader.parse("""
                days:
                  - { date: 2026-12-07, expectedMinutes: 480 }
                attendance:
                  - { date: 2026-12-07, start: "13:00", end: "17:00" }
                  - { date: 2026-12-07, start: "08:00", end: "12:00" }
                """).getFirst();

        assertEquals(TimeSet.of(Interval.of("08:00", "12:00"), Interval.of("13:00", "17:00")), day.attendance());
        assertEquals(480, day.attendance().duration()); // the gap 12:00-13:00 is not counted
    }

    @Test
    void optionalFieldsHaveDefaults() throws IOException {
        Day day = InputLoader.parse("""
                days:
                  - { date: 2026-12-13, expectedMinutes: 0 }
                """).getFirst();

        assertFalse(day.holiday());
        assertEquals(TimeSet.EMPTY, day.expectedWindow());
        assertEquals(TimeSet.EMPTY, day.attendance()); // a day without attendance worked 0 minutes
    }

    @Test
    void readsHolidayFlag() throws IOException {
        Day day = InputLoader.parse("""
                days:
                  - { date: 2026-12-25, holiday: true, expectedMinutes: 0 }
                """).getFirst();
        assertTrue(day.holiday());
    }

    @Test
    void sortsDaysByDate() throws IOException {
        List<Day> days = InputLoader.parse("""
                days:
                  - { date: 2026-12-09, expectedMinutes: 0 }
                  - { date: 2026-12-07, expectedMinutes: 0 }
                """);
        assertEquals(LocalDate.of(2026, 12, 7), days.getFirst().date());
    }

    @Test
    void acceptsWeekdayInAnyCase() throws IOException {
        Day day = InputLoader.parse("""
                days:
                  - { date: 2026-12-07, weekday: monday, expectedMinutes: 0 }
                """).getFirst();
        assertEquals(DayOfWeek.MONDAY, day.weekday());
    }

    @Test
    void acceptsUnquotedTimes() throws IOException {
        // YAML 1.1 could read an unquoted 12:30 as the number 750 (base 60). Jackson keeps it as text; this test guards that.
        Day day = InputLoader.parse("""
                days:
                  - { date: 2026-12-07, expectedMinutes: 0 }
                attendance:
                  - { date: 2026-12-07, start: 9:00, end: 12:30 }
                """).getFirst();
        assertEquals(TimeSet.of(Interval.of("09:00", "12:30")), day.attendance());
    }

    @Test
    void readsJson() throws IOException {
        Day day = InputLoader.parse("""
                {"days": [{"date": "2026-12-07", "expectedMinutes": 480}],
                 "attendance": [{"date": "2026-12-07", "start": "08:00", "end": "12:00"}]}
                """).getFirst();
        assertEquals(240, day.attendance().duration());
    }

    // --- rejecting bad input ---

    @Test
    void rejectsWrongWeekday() {
        String message = errorFor("""
                days:
                  - { date: 2026-12-07, weekday: SUNDAY, expectedMinutes: 0 }
                """);
        assertEquals("Input error on 2026-12-07: weekday is SUNDAY but the date is a MONDAY", message);
    }

    @Test
    void rejectsAttendanceWithoutDayInformation() {
        String message = errorFor("""
                days:
                  - { date: 2026-12-07, expectedMinutes: 480 }
                attendance:
                  - { date: 2026-12-08, start: "08:00", end: "12:00" }
                """);
        assertEquals("Input error on 2026-12-08: there is attendance but no day information for this date", message);
    }

    @Test
    void rejectsMissingExpectedMinutes() {
        String message = errorFor("""
                days:
                  - { date: 2026-12-07 }
                """);
        assertEquals("Input error on 2026-12-07: expectedMinutes is missing (use 0 on days off)", message);
    }

    @Test
    void rejectsDuplicateDate() {
        String message = errorFor("""
                days:
                  - { date: 2026-12-07, expectedMinutes: 480 }
                  - { date: 2026-12-07, expectedMinutes: 0 }
                """);
        assertEquals("Input error on 2026-12-07: this date appears twice in days", message);
    }

    @Test
    void rejectsBadIntervalAndNamesTheDate() {
        String message = errorFor("""
                days:
                  - { date: 2026-12-07, expectedMinutes: 480 }
                attendance:
                  - { date: 2026-12-07, start: "12:00", end: "08:00" }
                """);
        assertTrue(message.startsWith("Input error on 2026-12-07: Invalid interval"), message);
    }

    @Test
    void rejectsUnknownField() {
        // A typo must fail loudly instead of being ignored.
        assertThrows(IOException.class, () -> InputLoader.parse("""
                days:
                  - { date: 2026-12-07, expectedMinute: 480 }
                """));
    }

    @Test
    void rejectsEmptyInput() {
        assertEquals("Input error: the input has no days", errorFor("days: []"));
    }

    // --- helpers ---

    private static List<Integer> hoursPerDay(List<Day> days) {
        return days.stream().map(day -> day.attendance().duration() / 60).toList();
    }

    private static String errorFor(String yaml) {
        return assertThrows(IllegalArgumentException.class, () -> InputLoader.parse(yaml)).getMessage();
    }
}
