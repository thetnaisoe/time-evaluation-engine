package de.thetnaingsoe.timeeval.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads the wage rules from a YAML file and turns every formula into an expression that can run.
 * All mistakes (typos, unknown names, wrong kinds of values) are found here, before any calculation.
 */
public final class RuleLoader {

    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory());
    private static final Pattern WAGE_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    private RuleLoader() {
    }

    public static List<Rule> load(Path file) throws IOException {
        return parse(Files.readString(file));
    }

    /** Returns the rules in file order. */
    public static List<Rule> parse(String yaml) throws IOException {
        RulesFile file = YAML.readValue(yaml, RulesFile.class);
        if (file.wages() == null || file.wages().isEmpty()) {
            throw new IllegalArgumentException("Rule error: the rule file has no wages");
        }

        OperatorRegistry operators = OperatorRegistry.standard();
        List<Rule> rules = new ArrayList<>();
        Set<String> definedAbove = new HashSet<>(); // decision 2 in CLAUDE.md: a rule may only use wages above it
        for (WageEntry entry : file.wages()) {
            Rule rule = toRule(entry, operators, definedAbove);
            definedAbove.add(rule.name());
            rules.add(rule);
        }
        return List.copyOf(rules);
    }

    private static Rule toRule(WageEntry entry, OperatorRegistry operators, Set<String> definedAbove) {
        String name = entry.name();
        if (name == null || !WAGE_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException(
                    "Rule error: invalid wage name '" + name + "' (use letters, digits and _, e.g. DAILY_OT)");
        }
        try {
            if (definedAbove.contains(name)) {
                throw new IllegalArgumentException("the name " + name + " is used twice");
            }
            if (operators.find(name).isPresent()) {
                throw new IllegalArgumentException("the name " + name + " is already an operator");
            }
            Level level = parseLevel(entry.level());
            if (entry.formula() == null || entry.formula().isBlank()) {
                throw new IllegalArgumentException("formula is missing");
            }
            Node formula = FormulaParser.parse(entry.formula());
            MinutesExpression expression = new ExpressionBuilder(operators, definedAbove).buildMinutes(formula);
            return new Rule(name, level, formula.toString(), expression);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Rule error in " + name + ": " + e.getMessage());
        }
    }

    private static Level parseLevel(String text) {
        if (text == null) {
            throw new IllegalArgumentException("level is missing (use DAY, WEEK or MONTH)");
        }
        Level level;
        try {
            level = Level.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown level '" + text + "' (use DAY, WEEK or MONTH)");
        }
        if (level != Level.DAY) {
            throw new IllegalArgumentException("level " + level + " is not supported yet");
        }
        return level;
    }

    // --- The file's shape, exactly as written. ---

    record RulesFile(List<WageEntry> wages) {
    }

    record WageEntry(String name, String level, String formula) {
    }
}
