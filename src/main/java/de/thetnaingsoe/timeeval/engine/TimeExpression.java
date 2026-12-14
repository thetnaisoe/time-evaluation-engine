package de.thetnaingsoe.timeeval.engine;

import de.thetnaingsoe.timeeval.time.TimeSet;

/** A formula part that gives a set of minutes within the day, such as attendance. */
@FunctionalInterface
public interface TimeExpression extends Expression {
    TimeSet evaluate(Scope scope);
}
