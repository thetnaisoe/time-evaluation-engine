package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;

import java.util.List;

/** subtract(a, b): a minus b. The result can be negative; wrap it in atLeastZero(...) if it must not be. */
public final class Subtract implements Operator {

    @Override
    public String name() {
        return "subtract";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 2);
        MinutesExpression a = builder.buildMinutes(args.get(0));
        MinutesExpression b = builder.buildMinutes(args.get(1));
        return (MinutesExpression) scope -> a.evaluate(scope) - b.evaluate(scope);
    }
}
