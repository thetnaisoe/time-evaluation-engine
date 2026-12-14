package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;

import java.util.List;

/**
 * above(value, threshold): how far the value is above the threshold, never below 0.
 * Example: above(600, 480) = 120 and above(400, 480) = 0. Same as atLeastZero(subtract(value, threshold)).
 */
public final class Above implements Operator {

    @Override
    public String name() {
        return "above";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 2);
        MinutesExpression value = builder.buildMinutes(args.get(0));
        MinutesExpression threshold = builder.buildMinutes(args.get(1));
        return (MinutesExpression) scope -> Math.max(0, value.evaluate(scope) - threshold.evaluate(scope));
    }
}
