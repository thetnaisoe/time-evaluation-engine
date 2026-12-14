package de.thetnaingsoe.timeeval;

import de.thetnaingsoe.timeeval.engine.Level;
import de.thetnaingsoe.timeeval.engine.Rule;
import de.thetnaingsoe.timeeval.engine.WageResult;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Formats the rules and their results as plain text:
 * first every rule with its formula (so each value can be traced back to how it was calculated),
 * then one table per level with a row per period and a column per wage. Values are hours:minutes.
 */
public final class Report {

    private Report() {
    }

    public static String format(List<Rule> rules, List<WageResult> results) {
        StringBuilder text = new StringBuilder();

        // 1. The rules, in file order.
        int nameWidth = rules.stream().mapToInt(rule -> rule.name().length()).max().orElse(0);
        text.append("Rules (all values below are hours:minutes)\n");
        for (Rule rule : rules) {
            text.append("  ").append(padRight(rule.name(), nameWidth))
                    .append("  ").append(padRight(rule.level().toString(), 5))
                    .append("  ").append(rule.formula()).append('\n');
        }

        // 2. One table per level.
        for (Level level : Level.values()) {
            List<String> wages = rules.stream().filter(rule -> rule.level() == level).map(Rule::name).toList();
            if (!wages.isEmpty()) {
                text.append('\n').append(table(level, wages, results));
            }
        }
        return text.toString();
    }

    /** 150 -> "2:30", 2520 -> "42:00", -45 -> "-0:45". */
    static String hours(int minutes) {
        int abs = Math.abs(minutes);
        return (minutes < 0 ? "-" : "") + abs / 60 + ":" + String.format("%02d", abs % 60);
    }

    private static String table(Level level, List<String> wages, List<WageResult> results) {
        // period -> (wage -> minutes), in the order the evaluator produced them
        Map<String, Map<String, Integer>> rows = new LinkedHashMap<>();
        for (WageResult result : results) {
            if (wages.contains(result.wage())) {
                rows.computeIfAbsent(label(level, result.period()), period -> new HashMap<>())
                        .put(result.wage(), result.minutes());
            }
        }

        int periodWidth = level.toString().length();
        for (String period : rows.keySet()) {
            periodWidth = Math.max(periodWidth, period.length());
        }

        StringBuilder table = new StringBuilder(padRight(level.toString(), periodWidth));
        for (String wage : wages) {
            table.append("  ").append(wage);
        }
        table.append('\n');
        for (Map.Entry<String, Map<String, Integer>> row : rows.entrySet()) {
            table.append(padRight(row.getKey(), periodWidth));
            for (String wage : wages) {
                table.append("  ").append(padLeft(hours(row.getValue().get(wage)), wage.length()));
            }
            table.append('\n');
        }
        return table.toString();
    }

    /** Day rows also show the weekday: "2026-12-07 Mon". */
    private static String label(Level level, String period) {
        if (level != Level.DAY) {
            return period;
        }
        return period + " " + LocalDate.parse(period).getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }

    private static String padRight(String text, int width) {
        return text + " ".repeat(Math.max(0, width - text.length()));
    }

    private static String padLeft(String text, int width) {
        return " ".repeat(Math.max(0, width - text.length())) + text;
    }
}
