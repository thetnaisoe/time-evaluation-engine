package de.thetnaingsoe.timeeval.engine;

import de.thetnaingsoe.timeeval.input.Day;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Runs the rules on the input days and collects the wages: first all DAY rules, then WEEK, then MONTH.
 * Periods are written in ISO format: "2026-12-07" (day), "2026-12-07/2026-12-13" (week), "2026-12" (month).
 */
public final class Evaluator {

    private Evaluator() {
    }

    public static List<WageResult> evaluate(List<Rule> rules, List<Day> days) {
        List<WageResult> results = new ArrayList<>();

        // 1. DAY rules, day by day.
        Map<LocalDate, Map<String, Integer>> dayWages = new TreeMap<>();
        for (Day day : days) {
            Scope scope = Scope.ofDay(day);
            run(rules, Level.DAY, scope, day.date().toString(), results);
            dayWages.put(day.date(), scope.wages());
        }

        // 2. WEEK rules, Monday to Sunday. A week is identified by its Monday.
        Map<LocalDate, List<Map<String, Integer>>> daysByWeek = new TreeMap<>();
        dayWages.forEach((date, wages) -> daysByWeek.computeIfAbsent(mondayOf(date), m -> new ArrayList<>()).add(wages));

        Map<LocalDate, Map<String, Integer>> weekWages = new TreeMap<>();
        daysByWeek.forEach((monday, daysOfWeek) -> {
            Scope scope = Scope.ofPeriod(Map.of(Level.DAY, daysOfWeek));
            run(rules, Level.WEEK, scope, monday + "/" + monday.plusDays(6), results);
            weekWages.put(monday, scope.wages());
        });

        // 3. MONTH rules. A day counts in its own month; a week counts in the month of its Sunday (see README, Assumptions).
        Map<YearMonth, List<Map<String, Integer>>> daysByMonth = new TreeMap<>();
        dayWages.forEach((date, wages) -> daysByMonth.computeIfAbsent(YearMonth.from(date), m -> new ArrayList<>()).add(wages));

        Map<YearMonth, List<Map<String, Integer>>> weeksByMonth = new TreeMap<>();
        weekWages.forEach((monday, wages) ->
                weeksByMonth.computeIfAbsent(YearMonth.from(monday.plusDays(6)), m -> new ArrayList<>()).add(wages));

        Set<YearMonth> months = new TreeSet<>(daysByMonth.keySet());
        months.addAll(weeksByMonth.keySet());
        for (YearMonth month : months) {
            Scope scope = Scope.ofPeriod(Map.of(
                    Level.DAY, daysByMonth.getOrDefault(month, List.of()),
                    Level.WEEK, weeksByMonth.getOrDefault(month, List.of())));
            run(rules, Level.MONTH, scope, month.toString(), results);
        }
        return results;
    }

    /** Runs the rules of one level, in file order. Each result is stored so the rules below can use it. */
    private static void run(List<Rule> rules, Level level, Scope scope, String period, List<WageResult> results) {
        for (Rule rule : rules) {
            if (rule.level() == level) {
                int minutes = rule.expression().evaluate(scope);
                scope.put(rule.name(), minutes);
                results.add(new WageResult(rule.name(), period, minutes));
            }
        }
    }

    private static LocalDate mondayOf(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
