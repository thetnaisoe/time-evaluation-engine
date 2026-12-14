package de.thetnaingsoe.timeeval;

import de.thetnaingsoe.timeeval.engine.Evaluator;
import de.thetnaingsoe.timeeval.engine.RuleLoader;
import de.thetnaingsoe.timeeval.engine.WageResult;
import de.thetnaingsoe.timeeval.input.InputLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Scenario 5 of the spec, with the spec's own numbers: examples/rules-scenario-5.yaml on
 * examples/input-example-a.yaml and examples/input-example-b.yaml. No rules are written in Java.
 * Values are written as hours(...) so they can be compared with the spec at a glance.
 */
class Scenario5Test {

    private static final String WEEK = "2026-12-07/2026-12-13";
    private static final List<String> MON_TO_SUN = List.of(
            "2026-12-07", "2026-12-08", "2026-12-09", "2026-12-10", "2026-12-11", "2026-12-12", "2026-12-13");

    // --- Example A: Mon-Sun 10, 10, 8, 8, 6, 0, 0 = 42h ---

    @Test
    void exampleA() throws IOException {
        Map<String, Integer> values = run("examples/input-example-a.yaml");

        assertEquals(hours(42), values.get("WEEK_ATTENDANCE " + WEEK));
        // Before reconciliation (spec): daily overtime 4h, weekly overtime 2h.
        assertEquals(hours(4), values.get("WEEK_DAILY_OT " + WEEK));
        assertEquals(hours(2), values.get("WEEK_OVER_40H " + WEEK));
        // After reconciliation (spec): 4h daily overtime and 0h weekly overtime remaining.
        assertEquals(hours(0), values.get("WEEKLY_OT " + WEEK));
    }

    @Test
    void exampleADailyOvertimeStaysUnchanged() throws IOException {
        Map<String, Integer> values = run("examples/input-example-a.yaml");
        // 2h on Monday and Tuesday (10h each), nothing else
        assertEquals(List.of(hours(2), hours(2), 0, 0, 0, 0, 0), dailyOvertime(values));
    }

    // --- Example B: Mon-Sun 9, 9, 8, 8, 8, 4, 0 = 46h ---

    @Test
    void exampleB() throws IOException {
        Map<String, Integer> values = run("examples/input-example-b.yaml");

        assertEquals(hours(46), values.get("WEEK_ATTENDANCE " + WEEK));
        // Before reconciliation (spec): daily overtime 2h, weekly overtime 6h.
        assertEquals(hours(2), values.get("WEEK_DAILY_OT " + WEEK));
        assertEquals(hours(6), values.get("WEEK_OVER_40H " + WEEK));
        // After reconciliation (spec): 2h daily overtime and 4h weekly overtime remaining.
        assertEquals(hours(4), values.get("WEEKLY_OT " + WEEK));
    }

    @Test
    void exampleBDailyOvertimeStaysUnchanged() throws IOException {
        Map<String, Integer> values = run("examples/input-example-b.yaml");
        // 1h on Monday and Tuesday (9h each). Saturday's 4h is not daily overtime: Monday-Friday only.
        assertEquals(List.of(hours(1), hours(1), 0, 0, 0, 0, 0), dailyOvertime(values));
    }

    // --- Monthly totals ---

    @Test
    void monthlyTotals() throws IOException {
        Map<String, Integer> a = run("examples/input-example-a.yaml");
        assertEquals(hours(4), a.get("MONTH_DAILY_OT 2026-12"));
        assertEquals(hours(0), a.get("MONTH_WEEKLY_OT 2026-12"));

        Map<String, Integer> b = run("examples/input-example-b.yaml");
        assertEquals(hours(2), b.get("MONTH_DAILY_OT 2026-12"));
        assertEquals(hours(4), b.get("MONTH_WEEKLY_OT 2026-12"));
    }

    // --- helpers ---

    private static int hours(int hours) {
        return hours * 60;
    }

    /** Runs the scenario 5 rules on an input file. Returns "WAGE period" -> minutes. */
    private static Map<String, Integer> run(String input) throws IOException {
        List<WageResult> results = Evaluator.evaluate(
                RuleLoader.load(Path.of("examples/rules-scenario-5.yaml")),
                InputLoader.load(Path.of(input)));
        Map<String, Integer> values = new LinkedHashMap<>();
        for (WageResult result : results) {
            values.put(result.wage() + " " + result.period(), result.minutes());
        }
        return values;
    }

    private static List<Integer> dailyOvertime(Map<String, Integer> values) {
        return MON_TO_SUN.stream().map(date -> values.get("DAILY_OT " + date)).toList();
    }
}
