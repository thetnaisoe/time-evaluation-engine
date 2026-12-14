package de.thetnaingsoe.timeeval.engine;

import de.thetnaingsoe.timeeval.input.Day;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a formula can see while it runs:
 * <ul>
 *   <li>a DAY rule sees its day (attendance, expected window, weekday, holiday flag);</li>
 *   <li>a WEEK or MONTH rule sees the results of the lower levels inside its period, which sum() adds up;</li>
 *   <li>every rule sees the wages already calculated above it for the same day or period.</li>
 * </ul>
 */
public final class Scope {

    private final Day day; // null in WEEK and MONTH rules
    private final Map<Level, List<Map<String, Integer>>> parts; // lower-level results, e.g. the 7 days of a week
    private final Map<String, Integer> wages = new HashMap<>();

    private Scope(Day day, Map<Level, List<Map<String, Integer>>> parts) {
        this.day = day;
        this.parts = parts;
    }

    static Scope ofDay(Day day) {
        return new Scope(day, Map.of());
    }

    /**
     * @param parts for a week: DAY -> the results of its days.
     *              For a month: DAY -> the results of its days, WEEK -> the results of the weeks booked to it.
     */
    static Scope ofPeriod(Map<Level, List<Map<String, Integer>>> parts) {
        return new Scope(null, parts);
    }

    public Day day() {
        if (day == null) {
            // Cannot happen for loaded rules: the loader allows day operators only in DAY rules.
            throw new IllegalStateException("Only DAY rules can read the day");
        }
        return day;
    }

    public int wage(String name) {
        Integer value = wages.get(name);
        if (value == null) {
            // Cannot happen for loaded rules: the loader only lets a rule use wages defined above it.
            throw new IllegalStateException("Wage " + name + " has no value yet");
        }
        return value;
    }

    /** Adds up a lower-level wage over this period, e.g. ATTENDANCE over the days of a week. */
    public int sum(Level level, String wage) {
        int total = 0;
        for (Map<String, Integer> part : parts.getOrDefault(level, List.of())) {
            total += part.get(wage);
        }
        return total;
    }

    void put(String wage, int minutes) {
        wages.put(wage, minutes);
    }

    Map<String, Integer> wages() {
        return wages;
    }
}
