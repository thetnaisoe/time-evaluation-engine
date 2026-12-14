package de.thetnaingsoe.timeeval;

import de.thetnaingsoe.timeeval.engine.Evaluator;
import de.thetnaingsoe.timeeval.engine.RuleLoader;
import de.thetnaingsoe.timeeval.engine.WageResult;
import de.thetnaingsoe.timeeval.input.InputLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Scenarios 1-4 of the spec, run end to end on the example files:
 * examples/rules-scenarios-1-4.yaml on examples/input-scenarios-1-4.yaml. No rules are written in Java.
 */
class Scenarios1To4Test {

    private static List<WageResult> results;

    @BeforeAll
    static void evaluateExampleFiles() throws IOException {
        results = Evaluator.evaluate(
                RuleLoader.load(Path.of("examples/rules-scenarios-1-4.yaml")),
                InputLoader.load(Path.of("examples/input-scenarios-1-4.yaml")));
    }

    // --- Scenario 1: attendance duration ---

    @Test
    void attendanceSkipsTheGapBetweenIntervals() {
        // 08:00-12:00 (4h) + 12:30-17:00 (4.5h) = 8.5h; the 30-minute lunch gap is not counted
        assertEquals(510, minutes("ATTENDANCE", "2026-03-23"));
    }

    @Test
    void attendanceIsZeroWithoutWork() {
        assertEquals(0, minutes("ATTENDANCE", "2026-03-28"));
    }

    // --- Scenario 2: daily overtime ---

    @Test
    void dailyOvertimeIsAttendanceAboveExpected() {
        assertEquals(30, minutes("DAILY_OT", "2026-03-23"));  // 8.5h worked, 8h expected
        assertEquals(210, minutes("DAILY_OT", "2026-03-27")); // 11.5h worked, 8h expected
    }

    @Test
    void dailyOvertimeIsNeverBelowZero() {
        assertEquals(0, minutes("DAILY_OT", "2026-03-24"));   // only 7h worked
        assertEquals(0, minutes("DAILY_OT", "2026-03-30"));   // exactly 8h worked
    }

    @Test
    void dailyOvertimeOnADayWithNothingExpected() {
        // Nothing was expected on Sunday, so all 4h are overtime (see README, Assumptions).
        assertEquals(240, minutes("DAILY_OT", "2026-03-29"));
    }

    // --- Scenario 3: attendance outside the expected window (08:00-17:00 on workdays) ---

    @Test
    void outsideWindowCountsWorkBeforeTheStart() {
        assertEquals(60, minutes("OUTSIDE_WINDOW", "2026-03-25"));  // starts 07:00
    }

    @Test
    void outsideWindowCountsWorkAfterTheEnd() {
        assertEquals(120, minutes("OUTSIDE_WINDOW", "2026-03-26")); // ends 19:00
    }

    @Test
    void outsideWindowCountsWorkBeforeAndAfter() {
        assertEquals(180, minutes("OUTSIDE_WINDOW", "2026-03-27")); // 06:30-08:00 and 17:00-18:30
    }

    @Test
    void outsideWindowIsZeroForWorkInsideTheWindow() {
        assertEquals(0, minutes("OUTSIDE_WINDOW", "2026-03-23"));   // 08:00-17:00 exactly, with a gap
    }

    @Test
    void outsideWindowOnADayWithoutAWindow() {
        // No window on Sunday, so all 4h are outside it (see README, Assumptions).
        assertEquals(240, minutes("OUTSIDE_WINDOW", "2026-03-29"));
    }

    // --- Scenario 4: Sunday work and holiday work ---

    @Test
    void sundayThatIsNotAHoliday() {
        assertEquals(240, minutes("SUNDAY_WORK", "2026-03-29"));
        assertEquals(0, minutes("HOLIDAY_WORK", "2026-03-29"));
    }

    @Test
    void holidayThatIsNotASunday() {
        // Good Friday
        assertEquals(180, minutes("HOLIDAY_WORK", "2026-04-03"));
        assertEquals(0, minutes("SUNDAY_WORK", "2026-04-03"));
    }

    @Test
    void sundayThatIsAHolidayGivesOnlyHolidayWork() {
        // Easter Sunday: both a Sunday and a holiday, so only HOLIDAY_WORK counts
        assertEquals(360, minutes("HOLIDAY_WORK", "2026-04-05"));
        assertEquals(0, minutes("SUNDAY_WORK", "2026-04-05"));
    }

    @Test
    void normalWorkdayGivesNeither() {
        assertEquals(0, minutes("SUNDAY_WORK", "2026-03-23"));
        assertEquals(0, minutes("HOLIDAY_WORK", "2026-03-23"));
    }

    // --- Weekly and monthly totals ---

    @Test
    void weeklyAttendance() {
        // Week 1: 510 + 420 + 540 + 570 + 690 + 0 + 240
        assertEquals(2970, minutes("WEEK_ATTENDANCE", "2026-03-23/2026-03-29"));
        // Week 2: 480 + 480 + 480 + 480 + 180 + 0 + 360
        assertEquals(2460, minutes("WEEK_ATTENDANCE", "2026-03-30/2026-04-05"));
    }

    @Test
    void monthlyTotalsCountEachDayInItsOwnMonth() {
        // March: week 1 (2970) plus Mon 30 and Tue 31 March (480 + 480). April: 1-5 April.
        assertEquals(3930, minutes("MONTH_ATTENDANCE", "2026-03"));
        assertEquals(1500, minutes("MONTH_ATTENDANCE", "2026-04"));
        // March: 30 + 60 + 90 + 210 + 240. April: Good Friday 180 + Easter Sunday 360.
        assertEquals(630, minutes("MONTH_DAILY_OT", "2026-03"));
        assertEquals(540, minutes("MONTH_DAILY_OT", "2026-04"));
    }

    /** The value of one wage on one day or period. */
    private static int minutes(String wage, String period) {
        return results.stream()
                .filter(result -> result.wage().equals(wage) && result.period().equals(period))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No result for " + wage + " in " + period))
                .minutes();
    }
}
