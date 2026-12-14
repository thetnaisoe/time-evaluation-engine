package de.thetnaingsoe.timeeval.engine;

/** A formula part that gives a number of minutes, such as duration(attendance) or 480. */
@FunctionalInterface
public interface MinutesExpression extends Expression {
    int evaluate(Scope scope);
}
