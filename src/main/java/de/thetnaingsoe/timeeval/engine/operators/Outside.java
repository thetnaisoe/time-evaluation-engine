package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;
import de.thetnaingsoe.timeeval.engine.TimeExpression;

import java.util.List;

/** outside(times): all minutes of the day that are not in the time set. */
public final class Outside implements Operator {

    @Override
    public String name() {
        return "outside";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 1);
        TimeExpression times = builder.buildTimeSet(args.get(0));
        return (TimeExpression) scope -> times.evaluate(scope).complement();
    }
}
