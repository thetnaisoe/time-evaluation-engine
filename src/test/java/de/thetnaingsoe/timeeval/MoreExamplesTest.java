package de.thetnaingsoe.timeeval;

import de.thetnaingsoe.timeeval.engine.Evaluator;
import de.thetnaingsoe.timeeval.engine.RuleLoader;
import de.thetnaingsoe.timeeval.engine.WageResult;
import de.thetnaingsoe.timeeval.input.InputLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Rules beyond the five scenarios, end to end on the example files:
 * examples/rules-more-examples.yaml on examples/input-more-examples.yaml (Christmas week 2026).
 */
class MoreExamplesTest {

    private static final String WEEK = "2026-12-21/2026-12-27";
    private static final List<String> MON_TO_SUN = List.of(
            "2026-12-21", "2026-12-22", "2026-12-23", "2026-12-24", "2026-12-25", "2026-12-26", "2026-12-27");

    private static Map<String, Integer> values;

    @BeforeAll
    static void evaluateExampleFiles() throws IOException {
        List<WageResult> results = Evaluator.evaluate(
                RuleLoader.load(Path.of("examples/rules-more-examples.yaml")),
                InputLoader.load(Path.of("examples/input-more-examples.yaml")));
        values = new LinkedHashMap<>();
        for (WageResult result : results) {
            values.put(result.wage() + " " + result.period(), result.minutes());
        }
    }

    @Test
    void nightWorkBetween20And6() {
        // Mon early shift from 05:00: 1h. Tue late shift until 22:30: 2.5h.
        // Night shift Wed 22:00 to Thu 06:00, entered as two intervals: 2h + 6h. Fri-Sun: daytime work only.
        assertEquals(List.of(60, 150, 120, 360, 0, 0, 0), perDay("NIGHT_WORK"));
        assertEquals(690, values.get("WEEK_NIGHT_WORK " + WEEK));
    }

    @Test
    void weekendWork() {
        assertEquals(List.of(0, 0, 0, 0, 0, 0, 240), perDay("WEEKEND_WORK"));
    }

    @Test
    void sundayOrHolidayWorkCombinesTwoWagesWithAdd() {
        // Christmas Day (Friday, holiday) 4h, and the normal Sunday 4h
        assertEquals(List.of(0, 0, 0, 0, 240, 0, 240), perDay("SUNDAY_OR_HOLIDAY_WORK"));
        assertEquals(480, values.get("WEEK_SUNDAY_OR_HOLIDAY_WORK " + WEEK));
    }

    private static List<Integer> perDay(String wage) {
        return MON_TO_SUN.stream().map(date -> values.get(wage + " " + date)).toList();
    }
}
