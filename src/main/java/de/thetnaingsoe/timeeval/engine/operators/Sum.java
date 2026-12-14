package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.Level;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;

import java.util.List;

/**
 * sum(WAGE): adds up a lower-level wage over the current period.
 * In a WEEK rule, sum(ATTENDANCE) adds the 7 days. In a MONTH rule, sum(DAILY_OT) adds the days of the month,
 * and sum(WEEKLY_OT) adds the weeks whose Sunday is in the month (decision 5 in CLAUDE.md).
 */
public final class Sum implements Operator {

    @Override
    public String name() {
        return "sum";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 1);
        Level wageLevel = builder.lowerLevelOf(args.get(0));
        String wage = args.get(0).name();
        return (MinutesExpression) scope -> scope.sum(wageLevel, wage);
    }
}
