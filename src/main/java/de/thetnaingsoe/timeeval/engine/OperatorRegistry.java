package de.thetnaingsoe.timeeval.engine;

import de.thetnaingsoe.timeeval.engine.operators.Above;
import de.thetnaingsoe.timeeval.engine.operators.Add;
import de.thetnaingsoe.timeeval.engine.operators.AtLeastZero;
import de.thetnaingsoe.timeeval.engine.operators.Attendance;
import de.thetnaingsoe.timeeval.engine.operators.Between;
import de.thetnaingsoe.timeeval.engine.operators.Duration;
import de.thetnaingsoe.timeeval.engine.operators.ExpectedDuration;
import de.thetnaingsoe.timeeval.engine.operators.ExpectedWindow;
import de.thetnaingsoe.timeeval.engine.operators.Intersect;
import de.thetnaingsoe.timeeval.engine.operators.NotHoliday;
import de.thetnaingsoe.timeeval.engine.operators.OnHoliday;
import de.thetnaingsoe.timeeval.engine.operators.OnWeekdays;
import de.thetnaingsoe.timeeval.engine.operators.Outside;
import de.thetnaingsoe.timeeval.engine.operators.Subtract;
import de.thetnaingsoe.timeeval.engine.operators.Sum;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/** All operators that formulas can use, found by name. */
public final class OperatorRegistry {

    private final Map<String, Operator> byName = new TreeMap<>(); // sorted, so error messages list names A-Z

    private OperatorRegistry() {
    }

    /** To add an operator: write its class in the operators package and add one line here. */
    public static OperatorRegistry standard() {
        OperatorRegistry registry = new OperatorRegistry();
        // give a time set
        registry.add(new Attendance());
        registry.add(new ExpectedWindow());
        registry.add(new Outside());
        registry.add(new Intersect());
        registry.add(new Between());
        // give minutes
        registry.add(new Duration());
        registry.add(new ExpectedDuration());
        registry.add(new Subtract());
        registry.add(new AtLeastZero());
        registry.add(new Above());
        registry.add(new Add());
        // keep a value on some days, 0 on the others
        registry.add(new OnWeekdays());
        registry.add(new OnHoliday());
        registry.add(new NotHoliday());
        // add up a lower-level wage over a week or month
        registry.add(new Sum());
        return registry;
    }

    public Optional<Operator> find(String name) {
        return Optional.ofNullable(byName.get(name));
    }

    public Set<String> names() {
        return Collections.unmodifiableSet(byName.keySet());
    }

    private void add(Operator operator) {
        if (byName.putIfAbsent(operator.name(), operator) != null) {
            throw new IllegalStateException("Two operators are called " + operator.name());
        }
    }
}
