package de.thetnaingsoe.timeeval;

import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import de.thetnaingsoe.timeeval.engine.Evaluator;
import de.thetnaingsoe.timeeval.engine.Rule;
import de.thetnaingsoe.timeeval.engine.RuleLoader;
import de.thetnaingsoe.timeeval.input.Day;
import de.thetnaingsoe.timeeval.input.InputLoader;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

/**
 * Command line: java -jar time-evaluation-engine-1.0-SNAPSHOT.jar rules.yaml input.yaml
 * Prints the report, or one clear error line that names the file.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /** Runs the program and returns the exit code: 0 = ok, 1 = error in a file, 2 = wrong arguments. */
    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 2) {
            err.println("Usage: java -jar time-evaluation-engine-1.0-SNAPSHOT.jar <rules.yaml> <input.yaml>");
            return 2;
        }
        Path rulesFile = Path.of(args[0]);
        Path inputFile = Path.of(args[1]);

        Path current = rulesFile; // the file being read, for error messages
        try {
            List<Rule> rules = RuleLoader.load(rulesFile);
            current = inputFile;
            List<Day> days = InputLoader.load(inputFile);
            out.print(Report.format(rules, Evaluator.evaluate(rules, days)));
            return 0;
        } catch (NoSuchFileException e) {
            err.println("File not found: " + current);
        } catch (UnrecognizedPropertyException e) {
            // A typo in a field name, e.g. "expectedMinute" instead of "expectedMinutes"
            err.println(current + ": unknown field '" + e.getPropertyName() + "'" + where(e.getLocation())
                    + ". Known fields: " + e.getKnownPropertyIds());
        } catch (JsonProcessingException e) {
            // Not valid YAML, or a value of the wrong type
            err.println(current + ": " + e.getOriginalMessage() + where(e.getLocation()));
        } catch (IOException e) {
            err.println(current + ": cannot read the file (" + e.getMessage() + ")");
        } catch (IllegalArgumentException e) {
            // Our own checks: "Input error on 2026-12-07: ..." or "Rule error in DAILY_OT: ..."
            err.println(current + ": " + e.getMessage());
        }
        return 1;
    }

    private static String where(JsonLocation location) {
        return location == null ? "" : " at line " + location.getLineNr();
    }
}
