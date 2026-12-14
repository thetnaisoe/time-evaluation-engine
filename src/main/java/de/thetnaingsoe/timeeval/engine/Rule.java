package de.thetnaingsoe.timeeval.engine;

/**
 * One wage definition from the rule file, ready to run.
 *
 * @param formula the formula as text, kept for messages and traces
 */
public record Rule(String name, Level level, String formula, MinutesExpression expression) {
}
