package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.MinutesExpression;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** onWeekdays(value, MONDAY, ...): the value on the listed weekdays, 0 on all other days. */
public final class OnWeekdays implements Operator {

    @Override
    public String name() {
        return "onWeekdays";
    }

    @Override
    public boolean needsDay() {
        return true;
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        if (args.size() < 2) {
            throw new IllegalArgumentException(
                    "onWeekdays needs a value and at least one weekday, e.g. onWeekdays(ATTENDANCE, SATURDAY, SUNDAY)");
        }
        MinutesExpression value = builder.buildMinutes(args.getFirst());
        Set<DayOfWeek> weekdays = EnumSet.noneOf(DayOfWeek.class);
        for (Node arg : args.subList(1, args.size())) {
            weekdays.add(parseWeekday(arg));
        }
        return (MinutesExpression) scope -> weekdays.contains(scope.day().weekday()) ? value.evaluate(scope) : 0;
    }

    private static DayOfWeek parseWeekday(Node arg) {
        try {
            if (arg.args().isEmpty()) {
                return DayOfWeek.valueOf(arg.name().toUpperCase(Locale.ROOT));
            }
        } catch (IllegalArgumentException e) {
            // fall through to the message below
        }
        throw new IllegalArgumentException("unknown weekday '" + arg + "', expected a name such as MONDAY");
    }
}
