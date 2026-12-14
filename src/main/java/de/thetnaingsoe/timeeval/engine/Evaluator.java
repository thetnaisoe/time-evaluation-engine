package de.thetnaingsoe.timeeval.engine;

import de.thetnaingsoe.timeeval.input.Day;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** Runs the rules on the input days and collects the wages. */
public final class Evaluator {

    private Evaluator() {
    }

    /** Returns the wages day by day, and in rule order within each day. */
    public static List<WageResult> evaluate(List<Rule> rules, List<Day> days) {
        List<WageResult> results = new ArrayList<>();
        for (Day day : days) {
            Scope scope = new Scope(day, new HashMap<>());
            for (Rule rule : rules) {
                int minutes = rule.expression().evaluate(scope);
                scope.wages().put(rule.name(), minutes); // the rules below can use this value
                results.add(new WageResult(rule.name(), day.date().toString(), minutes));
            }
        }
        return results;
    }
}
