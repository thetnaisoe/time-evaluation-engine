package de.thetnaingsoe.timeeval.engine;

import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a parsed formula (a tree of {@link Node}s) into an expression that can run.
 *
 * <p>A name means, checked in this order: a number ("480" minutes, "8h" hours, "30m" minutes),
 * an operator from the registry, or a wage defined above the current rule.
 * The kinds of values are checked here as well, so "duration(480)" fails when the rules are loaded.
 */
public final class ExpressionBuilder {

    private static final Pattern NUMBER = Pattern.compile("(\\d+)(h|m)?");

    private final OperatorRegistry operators;
    private final Set<String> wagesDefinedAbove;

    public ExpressionBuilder(OperatorRegistry operators, Set<String> wagesDefinedAbove) {
        this.operators = operators;
        this.wagesDefinedAbove = Set.copyOf(wagesDefinedAbove);
    }

    public Expression build(Node node) {
        Matcher number = NUMBER.matcher(node.name());
        if (number.matches()) {
            expectNoArgs(node);
            int minutes = Integer.parseInt(number.group(1)) * ("h".equals(number.group(2)) ? 60 : 1);
            return (MinutesExpression) scope -> minutes;
        }

        Optional<Operator> operator = operators.find(node.name());
        if (operator.isPresent()) {
            return operator.get().build(node.args(), this);
        }

        if (wagesDefinedAbove.contains(node.name())) {
            expectNoArgs(node);
            String wage = node.name();
            return (MinutesExpression) scope -> scope.wage(wage);
        }

        throw new IllegalArgumentException("unknown name '" + node.name() + "'. It is not a number, not an operator ("
                + String.join(", ", operators.names()) + ") and not a wage defined above this rule");
    }

    /** Builds a formula part that must give a time set, such as attendance. */
    public TimeExpression buildTimeSet(Node node) {
        if (build(node) instanceof TimeExpression timeSet) {
            return timeSet;
        }
        throw new IllegalArgumentException("'" + node + "' gives minutes, but a time set is needed here");
    }

    /** Builds a formula part that must give minutes, such as duration(attendance). */
    public MinutesExpression buildMinutes(Node node) {
        if (build(node) instanceof MinutesExpression minutes) {
            return minutes;
        }
        throw new IllegalArgumentException(
                "'" + node + "' gives a time set, but minutes are needed here; wrap it in duration(...)");
    }

    private static void expectNoArgs(Node node) {
        if (!node.args().isEmpty()) {
            throw new IllegalArgumentException("'" + node.name() + "' takes no arguments");
        }
    }
}
