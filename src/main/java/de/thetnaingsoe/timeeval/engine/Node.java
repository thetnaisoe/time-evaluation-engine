package de.thetnaingsoe.timeeval.engine;

import java.util.List;
import java.util.stream.Collectors;

/**
 * One part of a parsed formula: a name with optional arguments.
 * "above(ATTENDANCE, 8h)" becomes Node("above", [Node("ATTENDANCE"), Node("8h")]).
 * The parser does not know what the names mean; {@link ExpressionBuilder} decides that.
 */
public record Node(String name, List<Node> args) {

    public Node {
        args = List.copyOf(args);
    }

    /** Prints the formula back as text, e.g. "above(ATTENDANCE, 8h)". */
    @Override
    public String toString() {
        if (args.isEmpty()) {
            return name;
        }
        return name + args.stream().map(Node::toString).collect(Collectors.joining(", ", "(", ")"));
    }
}
