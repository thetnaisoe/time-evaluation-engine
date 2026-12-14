package de.thetnaingsoe.timeeval.engine;

import de.thetnaingsoe.timeeval.input.Day;

import java.util.Map;

/** What a formula can see while it runs: the day, and the wages already calculated for that day. */
public record Scope(Day day, Map<String, Integer> wages) {

    public int wage(String name) {
        Integer value = wages.get(name);
        if (value == null) {
            // Cannot happen for loaded rules: the loader only lets a rule use wages defined above it.
            throw new IllegalStateException("Wage " + name + " has no value yet");
        }
        return value;
    }
}
