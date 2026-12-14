package de.thetnaingsoe.timeeval;

import de.thetnaingsoe.timeeval.engine.Evaluator;
import de.thetnaingsoe.timeeval.engine.Rule;
import de.thetnaingsoe.timeeval.engine.RuleLoader;
import de.thetnaingsoe.timeeval.input.InputLoader;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportTest {

    @Test
    void formatsExampleA() throws IOException {
        List<Rule> rules = RuleLoader.load(Path.of("examples/rules-scenario-5.yaml"));
        String report = Report.format(rules,
                Evaluator.evaluate(rules, InputLoader.load(Path.of("examples/input-example-a.yaml"))));

        assertEquals("""
                Rules (all values below are hours:minutes)
                  ATTENDANCE       DAY    duration(attendance)
                  DAILY_OT         DAY    onWeekdays(above(ATTENDANCE, 8h), MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
                  WEEK_ATTENDANCE  WEEK   sum(ATTENDANCE)
                  WEEK_OVER_40H    WEEK   above(WEEK_ATTENDANCE, 40h)
                  WEEK_DAILY_OT    WEEK   sum(DAILY_OT)
                  WEEKLY_OT        WEEK   above(WEEK_OVER_40H, WEEK_DAILY_OT)
                  MONTH_DAILY_OT   MONTH  sum(DAILY_OT)
                  MONTH_WEEKLY_OT  MONTH  sum(WEEKLY_OT)

                DAY             ATTENDANCE  DAILY_OT
                2026-12-07 Mon       10:00      2:00
                2026-12-08 Tue       10:00      2:00
                2026-12-09 Wed        8:00      0:00
                2026-12-10 Thu        8:00      0:00
                2026-12-11 Fri        6:00      0:00
                2026-12-12 Sat        0:00      0:00
                2026-12-13 Sun        0:00      0:00

                WEEK                   WEEK_ATTENDANCE  WEEK_OVER_40H  WEEK_DAILY_OT  WEEKLY_OT
                2026-12-07/2026-12-13            42:00           2:00           4:00       0:00

                MONTH    MONTH_DAILY_OT  MONTH_WEEKLY_OT
                2026-12            4:00             0:00
                """, report);
    }

    @Test
    void formatsHoursAndMinutes() {
        assertEquals("0:00", Report.hours(0));
        assertEquals("2:30", Report.hours(150));
        assertEquals("42:00", Report.hours(2520));
        assertEquals("-0:45", Report.hours(-45)); // subtract() can give negative values
    }
}
