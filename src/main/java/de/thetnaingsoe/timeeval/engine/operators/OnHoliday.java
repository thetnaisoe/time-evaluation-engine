package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;

import java.util.List;

/** onHoliday(value): the value on public holidays, 0 on all other days. */
public final class OnHoliday implements Operator {

    @Override
    public String name() {
        return "onHoliday";
    }

    @Override
    public boolean needsDay() {
        return true;
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 1);
        MinutesExpression value = builder.buildMinutes(args.get(0));
        return (MinutesExpression) scope -> scope.day().holiday() ? value.evaluate(scope) : 0;
    }
}
