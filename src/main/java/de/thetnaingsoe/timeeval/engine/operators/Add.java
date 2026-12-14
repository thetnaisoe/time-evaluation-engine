package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;

import java.util.List;

/**
 * add(a, b, ...): the sum of two or more values, e.g. add(SUNDAY_WORK, HOLIDAY_WORK).
 * Not to be confused with sum(WAGE), which adds up one wage over a week or month.
 */
public final class Add implements Operator {

    @Override
    public String name() {
        return "add";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        if (args.size() < 2) {
            throw new IllegalArgumentException(
                    "add needs at least 2 values but got " + args.size() + ", e.g. add(SUNDAY_WORK, HOLIDAY_WORK)");
        }
        List<MinutesExpression> values = args.stream().map(builder::buildMinutes).toList();
        return (MinutesExpression) scope -> values.stream().mapToInt(value -> value.evaluate(scope)).sum();
    }
}
