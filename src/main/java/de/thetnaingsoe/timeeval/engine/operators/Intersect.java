package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;
import de.thetnaingsoe.timeeval.engine.TimeExpression;

import java.util.List;

/** intersect(a, b): the minutes that are in both time sets. */
public final class Intersect implements Operator {

    @Override
    public String name() {
        return "intersect";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 2);
        TimeExpression a = builder.buildTimeSet(args.get(0));
        TimeExpression b = builder.buildTimeSet(args.get(1));
        return (TimeExpression) scope -> a.evaluate(scope).intersect(b.evaluate(scope));
    }
}
