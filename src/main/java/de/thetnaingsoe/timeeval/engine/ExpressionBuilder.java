package de.thetnaingsoe.timeeval.engine;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a parsed formula (a tree of {@link Node}s) into an expression that can run.
 *
 * <p>A name means, checked in this order: a number ("480" minutes, "8h" hours, "30m" minutes),
 * an operator from the registry, or a wage from the rule file.
 * The kinds of values and the levels are checked here as well, so mistakes fail when the rules are loaded.
 */
public final class ExpressionBuilder {

    private static final Pattern NUMBER = Pattern.compile("(\\d+)(h|m)?");

    private final OperatorRegistry operators;
    private final Level level;                 // the level of the rule being built
    private final Map<String, Level> allWages; // every wage in the rule file, with its level
    private final Set<String> wagesAbove;      // the wages defined above the rule being built

    public ExpressionBuilder(OperatorRegistry operators, Level level, Map<String, Level> allWages, Set<String> wagesAbove) {
        this.operators = operators;
        this.level = level;
        this.allWages = Map.copyOf(allWages);
        this.wagesAbove = Set.copyOf(wagesAbove);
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
            if (operator.get().needsDay() && level != Level.DAY) {
                throw new IllegalArgumentException(
                        "'" + node.name() + "' reads a single day, so it can only be used in DAY rules");
            }
            return operator.get().build(node.args(), this);
        }

        Level wageLevel = allWages.get(node.name());
        if (wageLevel != null) {
            expectNoArgs(node);
            return wageReference(node.name(), wageLevel);
        }

        throw new IllegalArgumentException("unknown name '" + node.name() + "'. It is not a number, not an operator ("
                + String.join(", ", operators.names()) + ") and not a wage in this rule file");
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

    /** For sum(): checks that the node is the name of a wage from a lower level, and returns that level. */
    public Level lowerLevelOf(Node node) {
        Level wageLevel = node.args().isEmpty() ? allWages.get(node.name()) : null;
        if (wageLevel == null || wageLevel.compareTo(level) >= 0) {
            throw new IllegalArgumentException("sum needs the name of a wage from a lower level than " + level
                    + ", e.g. sum(ATTENDANCE) in a WEEK rule, but got '" + node + "'");
        }
        return wageLevel;
    }

    /** Using another wage's value directly: it must be at the same level and defined above (see README, Trade-offs). */
    private MinutesExpression wageReference(String wage, Level wageLevel) {
        if (wageLevel.compareTo(level) > 0) {
            throw new IllegalArgumentException(wage + " is a " + wageLevel + " wage, so a " + level + " rule cannot use it");
        }
        if (wageLevel.compareTo(level) < 0) {
            throw new IllegalArgumentException(
                    wage + " is a " + wageLevel + " wage; use sum(" + wage + ") to add it up in a " + level + " rule");
        }
        if (!wagesAbove.contains(wage)) {
            throw new IllegalArgumentException(
                    wage + " is not defined above this rule; a rule can only use wages defined above it");
        }
        return scope -> scope.wage(wage);
    }

    private static void expectNoArgs(Node node) {
        if (!node.args().isEmpty()) {
            throw new IllegalArgumentException("'" + node.name() + "' takes no arguments");
        }
    }
}
