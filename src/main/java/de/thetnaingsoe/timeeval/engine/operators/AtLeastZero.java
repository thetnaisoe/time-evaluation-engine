package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;

import java.util.List;

/** atLeastZero(value): the value, or 0 if the value is negative. */
public final class AtLeastZero implements Operator {

    @Override
    public String name() {
        return "atLeastZero";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 1);
        MinutesExpression value = builder.buildMinutes(args.get(0));
        return (MinutesExpression) scope -> Math.max(0, value.evaluate(scope));
    }
}
