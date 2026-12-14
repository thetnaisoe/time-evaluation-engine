package de.thetnaingsoe.timeeval;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {

    @TempDir
    Path tempDir;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    @Test
    void printsTheReport() {
        int exitCode = run("examples/rules-scenario-5.yaml", "examples/input-example-b.yaml");

        assertEquals(0, exitCode);
        assertEquals("", err());
        // Example B: 2h daily overtime, 4h weekly overtime remaining
        assertTrue(out().contains("2026-12-07/2026-12-13            46:00           6:00           2:00       4:00"),
                out());
    }

    @Test
    void wrongNumberOfArgumentsShowsUsage() {
        assertEquals(2, run("examples/rules-scenario-5.yaml"));
        assertTrue(err().startsWith("Usage: java -jar"), err());
    }

    @Test
    void missingFileIsNamed() {
        assertEquals(1, run("examples/rules-scenario-5.yaml", "no-such-input.yaml"));
        assertEquals("File not found: no-such-input.yaml", err().strip());
    }

    @Test
    void ruleErrorNamesTheFile() throws IOException {
        Path rules = write("rules.yaml", """
                wages:
                  - name: X
                    level: DAY
                    formula: duration(attendence)
                """);
        assertEquals(1, run(rules.toString(), "examples/input-example-a.yaml"));
        assertTrue(err().startsWith(rules + ": Rule error in X: unknown name 'attendence'"), err());
        assertEquals("", out()); // nothing is printed when the rules are wrong
    }

    @Test
    void inputErrorNamesTheFile() throws IOException {
        Path input = write("input.yaml", """
                days:
                  - { date: 2026-12-07, weekday: SUNDAY, expectedMinutes: 0 }
                """);
        assertEquals(1, run("examples/rules-scenario-5.yaml", input.toString()));
        assertEquals(input + ": Input error on 2026-12-07: weekday is SUNDAY but the date is a MONDAY", err().strip());
    }

    @Test
    void typoInAFieldNameIsExplained() throws IOException {
        Path input = write("input.yaml", """
                days:
                  - { date: 2026-12-07, expectedMinute: 480 }
                """);
        assertEquals(1, run("examples/rules-scenario-5.yaml", input.toString()));
        assertTrue(err().startsWith(input + ": unknown field 'expectedMinute' at line 2. Known fields: "), err());
    }

    // --- helpers ---

    private int run(String... args) {
        return Main.run(args, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    private Path write(String name, String content) throws IOException {
        return Files.writeString(tempDir.resolve(name), content);
    }

    private String out() {
        return out.toString(StandardCharsets.UTF_8);
    }

    private String err() {
        return err.toString(StandardCharsets.UTF_8);
    }
}
