package de.thetnaingsoe.timeeval.engine;

import de.thetnaingsoe.timeeval.input.InputLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** WEEK and MONTH rules: sum() over periods, the month boundary (see README, Assumptions), and level mistakes. */
class AggregationTest {

    /**
     * One week that spans two months: Mon 2026-11-30 to Sun 2026-12-06.
     * 2h on Monday (November), 1h on each of the 6 days in December. 8h in total.
     */
    private static final String WEEK_ACROSS_MONTHS = """
            days:
              - { date: 2026-11-30, expectedMinutes: 0 }
              - { date: 2026-12-01, expectedMinutes: 0 }
              - { date: 2026-12-02, expectedMinutes: 0 }
              - { date: 2026-12-03, expectedMinutes: 0 }
              - { date: 2026-12-04, expectedMinutes: 0 }
              - { date: 2026-12-05, expectedMinutes: 0 }
              - { date: 2026-12-06, expectedMinutes: 0 }
            attendance:
              - { date: 2026-11-30, start: "08:00", end: "10:00" }
              - { date: 2026-12-01, start: "08:00", end: "09:00" }
              - { date: 2026-12-02, start: "08:00", end: "09:00" }
              - { date: 2026-12-03, start: "08:00", end: "09:00" }
              - { date: 2026-12-04, start: "08:00", end: "09:00" }
              - { date: 2026-12-05, start: "08:00", end: "09:00" }
              - { date: 2026-12-06, start: "08:00", end: "09:00" }
            """;

    @Test
    void weekSumsItsDays() throws IOException {
        Map<String, Integer> values = run(Path.of("examples/input-example-a.yaml"), """
                wages:
                  - name: ATTENDANCE
                    level: DAY
                    formula: duration(attendance)
                  - name: WEEK_ATTENDANCE
                    level: WEEK
                    formula: sum(ATTENDANCE)
                  - name: WEEK_OVER_40H
                    level: WEEK
                    formula: above(WEEK_ATTENDANCE, 40h)
                """);

        // Example A: 10 + 10 + 8 + 8 + 6 + 0 + 0 = 42h
        assertEquals(2520, values.get("WEEK_ATTENDANCE 2026-12-07/2026-12-13"));
        assertEquals(120, values.get("WEEK_OVER_40H 2026-12-07/2026-12-13"));
    }

    @Test
    void monthCountsDaysByDateAndWeeksByTheirSunday() throws IOException {
        Map<String, Integer> values = run(WEEK_ACROSS_MONTHS, """
                wages:
                  - name: ATTENDANCE
                    level: DAY
                    formula: duration(attendance)
                  - name: WEEK_ATTENDANCE
                    level: WEEK
                    formula: sum(ATTENDANCE)
                  - name: MONTH_FROM_DAYS
                    level: MONTH
                    formula: sum(ATTENDANCE)
                  - name: MONTH_FROM_WEEKS
                    level: MONTH
                    formula: sum(WEEK_ATTENDANCE)
                """);

        assertEquals(480, values.get("WEEK_ATTENDANCE 2026-11-30/2026-12-06"));

        // Days are booked by their own date: 2h in November, 6h in December.
        assertEquals(120, values.get("MONTH_FROM_DAYS 2026-11"));
        assertEquals(360, values.get("MONTH_FROM_DAYS 2026-12"));

        // The week ends on Sunday 2026-12-06, so the whole week is booked to December (see README, Assumptions).
        assertEquals(0, values.get("MONTH_FROM_WEEKS 2026-11"));
        assertEquals(480, values.get("MONTH_FROM_WEEKS 2026-12"));
    }

    @Test
    void resultsComeLevelByLevelInIsoPeriods() throws IOException {
        List<WageResult> results = Evaluator.evaluate(RuleLoader.parse("""
                wages:
                  - name: ATTENDANCE
                    level: DAY
                    formula: duration(attendance)
                  - name: WEEK_ATTENDANCE
                    level: WEEK
                    formula: sum(ATTENDANCE)
                  - name: MONTH_ATTENDANCE
                    level: MONTH
                    formula: sum(ATTENDANCE)
                """), InputLoader.parse(WEEK_ACROSS_MONTHS));

        List<String> periods = results.stream().map(WageResult::period).toList();
        assertEquals(List.of(
                "2026-11-30", "2026-12-01", "2026-12-02", "2026-12-03", "2026-12-04", "2026-12-05", "2026-12-06",
                "2026-11-30/2026-12-06",
                "2026-11", "2026-12"), periods);
    }

    @Test
    void lowerLevelWageCanBeDefinedAnywhereInTheFile() throws IOException {
        // Same-level wages must be defined above, but lower-level wages can be anywhere in the file.
        Map<String, Integer> values = run(WEEK_ACROSS_MONTHS, """
                wages:
                  - name: WEEK_ATTENDANCE
                    level: WEEK
                    formula: sum(ATTENDANCE)
                  - name: ATTENDANCE
                    level: DAY
                    formula: duration(attendance)
                """);
        assertEquals(480, values.get("WEEK_ATTENDANCE 2026-11-30/2026-12-06"));
    }

    // --- level mistakes are found when the rules are loaded ---

    @Test
    void rejectsDayWageWithoutSumInAWeekRule() {
        assertEquals("Rule error in WEEK_TOTAL: ATTENDANCE is a DAY wage; use sum(ATTENDANCE) to add it up "
                + "in a WEEK rule", errorFor("""
                wages:
                  - { name: ATTENDANCE, level: DAY, formula: "duration(attendance)" }
                  - { name: WEEK_TOTAL, level: WEEK, formula: "ATTENDANCE" }
                """));
    }

    @Test
    void rejectsDayOperatorInAWeekRule() {
        assertEquals("Rule error in WEEK_TOTAL: 'attendance' reads a single day, so it can only be used in DAY rules",
                errorFor("""
                        wages:
                          - { name: WEEK_TOTAL, level: WEEK, formula: "duration(attendance)" }
                        """));
    }

    @Test
    void rejectsHigherLevelWageInADayRule() {
        assertEquals("Rule error in X: WEEK_TOTAL is a WEEK wage, so a DAY rule cannot use it", errorFor("""
                wages:
                  - { name: ATTENDANCE, level: DAY, formula: "duration(attendance)" }
                  - { name: WEEK_TOTAL, level: WEEK, formula: "sum(ATTENDANCE)" }
                  - { name: X, level: DAY, formula: "WEEK_TOTAL" }
                """));
    }

    @Test
    void rejectsSumInADayRule() {
        assertEquals("Rule error in X: sum needs the name of a wage from a lower level than DAY, "
                + "e.g. sum(ATTENDANCE) in a WEEK rule, but got 'ATTENDANCE'", errorFor("""
                wages:
                  - { name: ATTENDANCE, level: DAY, formula: "duration(attendance)" }
                  - { name: X, level: DAY, formula: "sum(ATTENDANCE)" }
                """));
    }

    @Test
    void rejectsSumOfAFormula() {
        assertEquals("Rule error in X: sum needs the name of a wage from a lower level than WEEK, "
                + "e.g. sum(ATTENDANCE) in a WEEK rule, but got 'above(ATTENDANCE, 8h)'", errorFor("""
                wages:
                  - { name: ATTENDANCE, level: DAY, formula: "duration(attendance)" }
                  - { name: X, level: WEEK, formula: "sum(above(ATTENDANCE, 8h))" }
                """));
    }

    // --- helpers ---

    /** Returns "WAGE period" -> minutes. */
    private static Map<String, Integer> run(String input, String rules) throws IOException {
        return toMap(Evaluator.evaluate(RuleLoader.parse(rules), InputLoader.parse(input)));
    }

    private static Map<String, Integer> run(Path input, String rules) throws IOException {
        return toMap(Evaluator.evaluate(RuleLoader.parse(rules), InputLoader.load(input)));
    }

    private static Map<String, Integer> toMap(List<WageResult> results) {
        Map<String, Integer> values = new LinkedHashMap<>();
        for (WageResult result : results) {
            values.put(result.wage() + " " + result.period(), result.minutes());
        }
        return values;
    }

    private static String errorFor(String yaml) {
        return assertThrows(IllegalArgumentException.class, () -> RuleLoader.parse(yaml)).getMessage();
    }
}
