package de.thetnaingsoe.timeeval.engine;

/** One output line: a wage, the day or period it belongs to, and its value in minutes. */
public record WageResult(String wage, String period, int minutes) {
}
