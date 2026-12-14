package de.thetnaingsoe.timeeval.engine;

import java.util.List;

/**
 * One formula function, such as duration or above. Each operator is a small class in the
 * operators package and is registered by name in {@link OperatorRegistry}.
 */
public interface Operator {

    /** The name used in formulas, e.g. "duration". */
    String name();

    /**
     * Turns the operator's arguments into an expression that can run. This is called once, when the
     * rules are loaded, so a wrong formula is found before any calculation runs.
     */
    Expression build(List<Node> args, ExpressionBuilder builder);

    /** True if the operator reads the day (attendance, weekday, holiday ...), so it only works in DAY rules. */
    default boolean needsDay() {
        return false;
    }

    /** Helper for build(): stops with a clear message if the number of arguments is wrong. */
    default void expectArgCount(List<Node> args, int count) {
        if (args.size() != count) {
            throw new IllegalArgumentException(name() + " needs " + count + " argument(s) but got " + args.size());
        }
    }
}
