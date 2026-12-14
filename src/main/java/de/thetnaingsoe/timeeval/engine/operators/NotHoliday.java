package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;

import java.util.List;

/** notHoliday(value): the value on days that are not public holidays, 0 on holidays. */
public final class NotHoliday implements Operator {

    @Override
    public String name() {
        return "notHoliday";
    }

    @Override
    public boolean needsDay() {
        return true;
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 1);
        MinutesExpression value = builder.buildMinutes(args.get(0));
        return (MinutesExpression) scope -> scope.day().holiday() ? 0 : value.evaluate(scope);
    }
}
