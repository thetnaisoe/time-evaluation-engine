package de.thetnaingsoe.timeeval.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads the wage rules from a YAML file and turns every formula into an expression that can run.
 * All mistakes (typos, unknown names, wrong kinds of values, wrong levels) are found here, before any calculation.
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

        // Pass 1: the name and level of every wage, so a rule can use a lower-level wage from anywhere in the file.
        Map<String, Level> allWages = new LinkedHashMap<>();
        for (WageEntry entry : file.wages()) {
            String name = checkName(entry.name());
            try {
                if (allWages.containsKey(name)) {
                    throw new IllegalArgumentException("the name " + name + " is used twice");
                }
                if (operators.find(name).isPresent()) {
                    throw new IllegalArgumentException("the name " + name + " is already an operator");
                }
                allWages.put(name, parseLevel(entry.level()));
            } catch (IllegalArgumentException e) {
                throw ruleError(name, e);
            }
        }

        // Pass 2: build the formulas. Same-level wages must be defined above (decision 2 in CLAUDE.md).
        List<Rule> rules = new ArrayList<>();
        Set<String> wagesAbove = new HashSet<>();
        for (WageEntry entry : file.wages()) {
            String name = entry.name();
            Level level = allWages.get(name);
            try {
                if (entry.formula() == null || entry.formula().isBlank()) {
                    throw new IllegalArgumentException("formula is missing");
                }
                Node formula = FormulaParser.parse(entry.formula());
                MinutesExpression expression =
                        new ExpressionBuilder(operators, level, allWages, wagesAbove).buildMinutes(formula);
                rules.add(new Rule(name, level, formula.toString(), expression));
                wagesAbove.add(name);
            } catch (IllegalArgumentException e) {
                throw ruleError(name, e);
            }
        }
        return List.copyOf(rules);
    }

    private static String checkName(String name) {
        if (name == null || !WAGE_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException(
                    "Rule error: invalid wage name '" + name + "' (use letters, digits and _, e.g. DAILY_OT)");
        }
        return name;
    }

    private static Level parseLevel(String text) {
        if (text == null) {
            throw new IllegalArgumentException("level is missing (use DAY, WEEK or MONTH)");
        }
        try {
            return Level.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown level '" + text + "' (use DAY, WEEK or MONTH)");
        }
    }

    private static IllegalArgumentException ruleError(String name, IllegalArgumentException cause) {
        return new IllegalArgumentException("Rule error in " + name + ": " + cause.getMessage());
    }

    // --- The file's shape, exactly as written. ---

    record RulesFile(List<WageEntry> wages) {
    }

    record WageEntry(String name, String level, String formula) {
    }
}
