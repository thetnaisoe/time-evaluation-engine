package de.thetnaingsoe.timeeval.engine;

/**
 * A formula part that is ready to run. There are two kinds, and the loader checks that they fit together:
 * {@link TimeExpression} gives a set of minutes within the day, {@link MinutesExpression} gives a number of minutes.
 */
public interface Expression {
}
