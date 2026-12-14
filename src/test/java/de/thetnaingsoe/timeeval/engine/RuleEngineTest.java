package de.thetnaingsoe.timeeval.engine;

import de.thetnaingsoe.timeeval.input.InputLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleEngineTest {

    private static final String MONDAY = "2026-12-07";
    private static final String HOLIDAY = "2026-12-25"; // a Friday

    /**
     * Two test days.
     * Monday:  07:00-12:00 + 13:00-19:00 = 11h worked; expected 8h within 08:00-17:00.
     * Holiday: 10:00-14:00 = 4h worked; nothing expected (0 minutes, no window).
     */
    private static final String INPUT = """
            days:
              - { date: 2026-12-07, expectedMinutes: 480, expectedWindow: { start: "08:00", end: "17:00" } }
              - { date: 2026-12-25, holiday: true, expectedMinutes: 0 }
            attendance:
              - { date: 2026-12-07, start: "07:00", end: "12:00" }
              - { date: 2026-12-07, start: "13:00", end: "19:00" }
              - { date: 2026-12-25, start: "10:00", end: "14:00" }
            """;

    // --- a whole rule file ---

    @Test
    void tinyRuleFileEvaluates() throws IOException {
        List<Rule> rules = RuleLoader.parse("""
                wages:
                  - name: ATTENDANCE
                    level: DAY
                    formula: duration(attendance)
                  - name: DAILY_OT
                    level: DAY
                    formula: above(ATTENDANCE, expectedDuration)
                """);

        List<WageResult> results = Evaluator.evaluate(rules, InputLoader.parse(INPUT));

        // Day by day, in rule order within each day. On the holiday nothing is expected, so all 4h are overtime.
        assertEquals(List.of(
                new WageResult("ATTENDANCE", MONDAY, 660),
                new WageResult("DAILY_OT", MONDAY, 180),
                new WageResult("ATTENDANCE", HOLIDAY, 240),
                new WageResult("DAILY_OT", HOLIDAY, 240)), results);
    }

    // --- the operators ---

    @Test
    void timeSetOperators() throws IOException {
        Map<String, Map<String, Integer>> values = run(
                "ATTENDANCE = duration(attendance)",
                "IN_WINDOW = duration(intersect(attendance, expectedWindow))",
                "OUTSIDE_WINDOW = duration(intersect(attendance, outside(expectedWindow)))");

        // Monday: 07-08 and 17-19 are outside the window.
        assertEquals(Map.of("ATTENDANCE", 660, "IN_WINDOW", 480, "OUTSIDE_WINDOW", 180), values.get(MONDAY));
        // Holiday: no window, so all work is outside it (see README, Assumptions).
        assertEquals(Map.of("ATTENDANCE", 240, "IN_WINDOW", 0, "OUTSIDE_WINDOW", 240), values.get(HOLIDAY));
    }

    @Test
    void minuteOperators() throws IOException {
        Map<String, Map<String, Integer>> values = run(
                "ATTENDANCE = duration(attendance)",
                "EXPECTED = expectedDuration",
                "DIFFERENCE = subtract(EXPECTED, ATTENDANCE)",
                "NOT_NEGATIVE = atLeastZero(DIFFERENCE)",
                "OVER_8H = above(ATTENDANCE, 8h)",
                "OVER_600 = above(ATTENDANCE, 600)",
                "HALF_HOUR = 30m");

        assertEquals(Map.of("ATTENDANCE", 660, "EXPECTED", 480, "DIFFERENCE", -180, "NOT_NEGATIVE", 0,
                "OVER_8H", 180, "OVER_600", 60, "HALF_HOUR", 30), values.get(MONDAY));
        assertEquals(Map.of("ATTENDANCE", 240, "EXPECTED", 0, "DIFFERENCE", -240, "NOT_NEGATIVE", 0,
                "OVER_8H", 0, "OVER_600", 0, "HALF_HOUR", 30), values.get(HOLIDAY));
    }

    @Test
    void dayFilters() throws IOException {
        Map<String, Map<String, Integer>> values = run(
                "ATTENDANCE = duration(attendance)",
                "MON_OR_FRI = onWeekdays(ATTENDANCE, MONDAY, friday)",
                "SUNDAY_ONLY = onWeekdays(ATTENDANCE, SUNDAY)",
                "ON_HOLIDAY = onHoliday(ATTENDANCE)",
                "NOT_HOLIDAY = notHoliday(ATTENDANCE)");

        assertEquals(Map.of("ATTENDANCE", 660, "MON_OR_FRI", 660, "SUNDAY_ONLY", 0,
                "ON_HOLIDAY", 0, "NOT_HOLIDAY", 660), values.get(MONDAY));
        assertEquals(Map.of("ATTENDANCE", 240, "MON_OR_FRI", 240, "SUNDAY_ONLY", 0,
                "ON_HOLIDAY", 240, "NOT_HOLIDAY", 0), values.get(HOLIDAY));
    }

    @Test
    void betweenGivesAFixedWindow() throws IOException {
        Map<String, Map<String, Integer>> values = run(
                "EARLY = duration(intersect(attendance, between(06:00, 08:00)))");

        assertEquals(Map.of("EARLY", 60), values.get(MONDAY));  // 07:00-08:00
        assertEquals(Map.of("EARLY", 0), values.get(HOLIDAY));  // starts 10:00
    }

    @Test
    void betweenWrapsAroundMidnight() throws IOException {
        // between(18:00, 07:30) is 00:00-07:30 plus 18:00-24:00
        Map<String, Map<String, Integer>> values = run(
                "OFF_HOURS = duration(intersect(attendance, between(18:00, 07:30)))");

        assertEquals(Map.of("OFF_HOURS", 90), values.get(MONDAY)); // 07:00-07:30 and 18:00-19:00
        assertEquals(Map.of("OFF_HOURS", 0), values.get(HOLIDAY)); // 10:00-14:00
    }

    @Test
    void betweenAtTheEdgesOfTheDay() throws IOException {
        Map<String, Map<String, Integer>> values = run(
                "LATE_EVENING = duration(between(22:00, 00:00))", // wraps, but 00:00-00:00 is empty: just 22:00-24:00
                "WHOLE_DAY = duration(between(00:00, 24:00))");

        assertEquals(Map.of("LATE_EVENING", 120, "WHOLE_DAY", 1440), values.get(MONDAY));
    }

    @Test
    void addSumsTwoOrMoreValues() throws IOException {
        Map<String, Map<String, Integer>> values = run(
                "ATTENDANCE = duration(attendance)",
                "EXPECTED = expectedDuration",
                "TOTAL = add(ATTENDANCE, EXPECTED, 30m)");

        assertEquals(Map.of("ATTENDANCE", 660, "EXPECTED", 480, "TOTAL", 1170), values.get(MONDAY));
        assertEquals(Map.of("ATTENDANCE", 240, "EXPECTED", 0, "TOTAL", 270), values.get(HOLIDAY));
    }

    // --- mistakes in the rule file are found when it is loaded ---

    @Test
    void rejectsBadBetween() {
        assertEquals("Rule error in X: between needs 2 argument(s) but got 1",
                ruleError("X = duration(between(22:00))"));
        assertEquals("Rule error in X: Invalid time '22h', expected HH:mm such as 08:00",
                ruleError("X = duration(between(22h, 06:00))"));
        assertEquals("Rule error in X: between needs two different times, but got 08:00 twice",
                ruleError("X = duration(between(08:00, 08:00))"));
        assertEquals("Rule error in X: Invalid time '25:00', the latest time is 24:00",
                ruleError("X = duration(between(22:00, 25:00))"));
    }

    @Test
    void rejectsAddWithOneValue() {
        assertEquals("Rule error in X: add needs at least 2 values but got 1, e.g. add(SUNDAY_WORK, HOLIDAY_WORK)",
                ruleError("X = add(30)"));
    }

    @Test
    void rejectsUnknownName() {
        String message = ruleError("X = duration(attendence)");
        assertTrue(message.startsWith("Rule error in X: unknown name 'attendence'. It is not a number, not an operator ("),
                message);
    }

    @Test
    void rejectsWageThatIsNotDefinedAbove() {
        assertEquals("Rule error in A: B is not defined above this rule; a rule can only use wages defined above it",
                ruleError("A = B", "B = 30"));
    }

    @Test
    void rejectsRuleThatUsesItself() {
        assertEquals("Rule error in A: A is not defined above this rule; a rule can only use wages defined above it",
                ruleError("A = above(A, 30)"));
    }

    @Test
    void rejectsTimeSetAsWageValue() {
        assertEquals("Rule error in X: 'attendance' gives a time set, but minutes are needed here; "
                + "wrap it in duration(...)", ruleError("X = attendance"));
    }

    @Test
    void rejectsMinutesWhereTimeSetIsNeeded() {
        assertEquals("Rule error in X: '480' gives minutes, but a time set is needed here",
                ruleError("X = duration(480)"));
    }

    @Test
    void rejectsWrongNumberOfArguments() {
        assertEquals("Rule error in X: above needs 2 argument(s) but got 1", ruleError("X = above(30)"));
    }

    @Test
    void rejectsUnknownWeekday() {
        assertEquals("Rule error in X: unknown weekday 'FUNDAY', expected a name such as MONDAY",
                ruleError("X = onWeekdays(30, FUNDAY)"));
    }

    @Test
    void rejectsSyntaxError() {
        assertEquals("Rule error in X: expected ')' at position 13 in 'above(30, 8h'", ruleError("X = above(30, 8h"));
    }

    @Test
    void rejectsDuplicateWageName() {
        assertEquals("Rule error in X: the name X is used twice", ruleError("X = 30", "X = 60"));
    }

    @Test
    void rejectsWageNamedLikeAnOperator() {
        assertEquals("Rule error in duration: the name duration is already an operator", ruleError("duration = 30"));
    }

    @Test
    void rejectsMissingOrUnknownLevel() {
        assertEquals("Rule error in X: level is missing (use DAY, WEEK or MONTH)", errorFor("""
                wages:
                  - name: X
                    formula: "30"
                """));
        assertEquals("Rule error in X: unknown level 'YEAR' (use DAY, WEEK or MONTH)", errorFor("""
                wages:
                  - name: X
                    level: YEAR
                    formula: "30"
                """));
    }

    @Test
    void rejectsMissingFormula() {
        assertEquals("Rule error in X: formula is missing", errorFor("""
                wages:
                  - name: X
                    level: DAY
                """));
    }

    @Test
    void rejectsUnknownField() {
        // A typo must fail loudly instead of being ignored.
        assertThrows(IOException.class, () -> RuleLoader.parse("""
                wages:
                  - name: X
                    level: DAY
                    formla: "30"
                """));
    }

    // --- helpers ---

    /**
     * Runs DAY rules written as "NAME = formula" on the two test days.
     * Returns date -> (wage -> minutes).
     */
    private static Map<String, Map<String, Integer>> run(String... rules) throws IOException {
        List<WageResult> results = Evaluator.evaluate(RuleLoader.parse(dayRules(rules)), InputLoader.parse(INPUT));
        Map<String, Map<String, Integer>> byDate = new TreeMap<>();
        for (WageResult result : results) {
            byDate.computeIfAbsent(result.period(), date -> new LinkedHashMap<>()).put(result.wage(), result.minutes());
        }
        return byDate;
    }

    private static String ruleError(String... rules) {
        return errorFor(dayRules(rules));
    }

    private static String errorFor(String yaml) {
        return assertThrows(IllegalArgumentException.class, () -> RuleLoader.parse(yaml)).getMessage();
    }

    /** Turns "NAME = formula" lines into a rule file with DAY rules. */
    private static String dayRules(String... rules) {
        StringBuilder yaml = new StringBuilder("wages:\n");
        for (String rule : rules) {
            String[] parts = rule.split("=", 2);
            yaml.append("  - name: ").append(parts[0].trim()).append('\n')
                    .append("    level: DAY\n")
                    .append("    formula: \"").append(parts[1].trim()).append("\"\n");
        }
        return yaml.toString();
    }
}
