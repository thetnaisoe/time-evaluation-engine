package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;
import de.thetnaingsoe.timeeval.engine.TimeExpression;

import java.util.List;

/** expectedWindow: the day's expected working time window, as a time set (empty on days off). */
public final class ExpectedWindow implements Operator {

    @Override
    public String name() {
        return "expectedWindow";
    }

    @Override
    public boolean needsDay() {
        return true;
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 0);
        return (TimeExpression) scope -> scope.day().expectedWindow();
    }
}
