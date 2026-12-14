package de.thetnaingsoe.timeeval.engine.operators;

import de.thetnaingsoe.timeeval.engine.Expression;
import de.thetnaingsoe.timeeval.engine.ExpressionBuilder;
import de.thetnaingsoe.timeeval.engine.Node;
import de.thetnaingsoe.timeeval.engine.Operator;
import de.thetnaingsoe.timeeval.engine.TimeExpression;
import de.thetnaingsoe.timeeval.time.Interval;
import de.thetnaingsoe.timeeval.time.TimeSet;

import java.util.ArrayList;
import java.util.List;

/**
 * between(start, end): a fixed time window of the day, e.g. between(06:00, 08:00).
 * If the end is before the start, the window wraps around midnight within the same day:
 * between(22:00, 06:00) is 00:00-06:00 plus 22:00-24:00. Typical use: night work,
 * duration(intersect(attendance, between(22:00, 06:00))).
 */
public final class Between implements Operator {

    @Override
    public String name() {
        return "between";
    }

    @Override
    public Expression build(List<Node> args, ExpressionBuilder builder) {
        expectArgCount(args, 2);
        int start = clockTime(args.get(0));
        int end = clockTime(args.get(1));
        if (start == end) {
            throw new IllegalArgumentException("between needs two different times, but got " + args.get(0) + " twice");
        }

        // The window is the same every day, so it is built once, here.
        List<Interval> parts = new ArrayList<>();
        if (start < end) {
            parts.add(new Interval(start, end));
        } else { // wraps around midnight: from start to the end of the day, and from the start of the day to end
            if (start < Interval.MINUTES_PER_DAY) {
                parts.add(new Interval(start, Interval.MINUTES_PER_DAY));
            }
            if (end > 0) {
                parts.add(new Interval(0, end));
            }
        }
        TimeSet window = new TimeSet(parts);
        return (TimeExpression) scope -> window;
    }

    private static int clockTime(Node arg) {
        if (!arg.args().isEmpty()) {
            throw new IllegalArgumentException("between needs clock times such as 22:00, but got '" + arg + "'");
        }
        return Interval.parseTime(arg.name());
    }
}
