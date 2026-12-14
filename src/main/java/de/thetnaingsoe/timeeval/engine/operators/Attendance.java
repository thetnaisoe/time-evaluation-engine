package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;
import de.thetnaingsoe.timeeval.engine.TimeExpression;

import java.util.List;

/** attendance: the minutes worked on the day, as a time set. */
public final class Attendance implements Operator {

    @Override
    public String name() {
        return "attendance";
    }

    @Override
    public boolean needsDay() {
        return true;
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 0);
        return (TimeExpression) scope -> scope.day().attendance();
    }
}
