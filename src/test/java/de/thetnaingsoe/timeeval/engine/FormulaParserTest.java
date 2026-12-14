package de.thetnaingsoe.timeeval.engine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FormulaParserTest {

    @Test
    void parsesCallWithArguments() {
        Node expected = new Node("above", List.of(new Node("ATTENDANCE", List.of()), new Node("8h", List.of())));
        assertEquals(expected, FormulaParser.parse("above(ATTENDANCE, 8h)"));
    }

    @Test
    void parsesNestedCalls() {
        String formula = "duration(intersect(attendance, outside(expectedWindow)))";
        assertEquals(formula, FormulaParser.parse(formula).toString());
    }

    @Test
    void readsClockTimesAsOneWord() {
        Node expected = new Node("between", List.of(new Node("22:00", List.of()), new Node("06:00", List.of())));
        assertEquals(expected, FormulaParser.parse("between(22:00, 06:00)"));
    }

    @Test
    void ignoresSpaces() {
        assertEquals("above(ATTENDANCE, 8h)", FormulaParser.parse("  above ( ATTENDANCE ,8h )  ").toString());
    }

    @Test
    void bareNameAndEmptyParenthesesMeanTheSame() {
        assertEquals(FormulaParser.parse("attendance"), FormulaParser.parse("attendance()"));
    }

    @Test
    void rejectsMissingClosingParenthesis() {
        assertEquals("expected ')' at position 21 in 'above(ATTENDANCE, 8h'", errorFor("above(ATTENDANCE, 8h"));
    }

    @Test
    void rejectsEmptyArgument() {
        assertEquals("expected a name or a number at position 18 in 'above(ATTENDANCE,)'", errorFor("above(ATTENDANCE,)"));
    }

    @Test
    void rejectsTextAfterTheFormula() {
        assertEquals("unexpected 'x' at position 12 in 'ATTENDANCE x'", errorFor("ATTENDANCE x"));
    }

    @Test
    void rejectsUnknownCharacters() {
        assertEquals("unexpected '-' at position 11 in 'ATTENDANCE-480'", errorFor("ATTENDANCE-480"));
    }

    private static String errorFor(String formula) {
        return assertThrows(IllegalArgumentException.class, () -> FormulaParser.parse(formula)).getMessage();
    }
}
