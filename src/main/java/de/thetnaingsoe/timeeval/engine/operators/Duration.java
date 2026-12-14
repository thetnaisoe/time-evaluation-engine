package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;
import de.thetnaingsoe.timeeval.engine.TimeExpression;

import java.util.List;

/** duration(times): the number of minutes in a time set. Gaps are not counted. */
public final class Duration implements Operator {

    @Override
    public String name() {
        return "duration";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 1);
        TimeExpression times = builder.buildTimeSet(args.get(0));
        return (MinutesExpression) scope -> times.evaluate(scope).duration();
    }
}
