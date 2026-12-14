package de.thetnaingsoe.timeeval.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads a formula such as "above(ATTENDANCE, 8h)" into a tree of {@link Node}s.
 *
 * <p>The whole grammar is one line:  node = word [ "(" node { "," node } ")" ]
 * where a word is letters, digits, "_" and ":" (so clock times such as 22:00 are one word).
 * Spaces between parts are ignored.
 */
public final class FormulaParser {

    private final String text;
    private int pos; // index of the next character to read

    private FormulaParser(String text) {
        this.text = text;
    }

    public static Node parse(String text) {
        FormulaParser parser = new FormulaParser(text);
        Node node = parser.readNode();
        parser.skipSpaces();
        if (parser.pos < text.length()) {
            throw parser.error("unexpected '" + text.charAt(parser.pos) + "'");
        }
        return node;
    }

    private Node readNode() {
        String name = readWord();
        List<Node> args = new ArrayList<>();
        if (tryRead('(')) {
            if (!tryRead(')')) { // "name()" is allowed and means the same as "name"
                do {
                    args.add(readNode());
                } while (tryRead(','));
                expect(')');
            }
        }
        return new Node(name, args);
    }

    private String readWord() {
        skipSpaces();
        int start = pos;
        while (pos < text.length() && isWordCharacter(text.charAt(pos))) {
            pos++;
        }
        if (start == pos) {
            throw error("expected a name or a number");
        }
        return text.substring(start, pos);
    }

    private static boolean isWordCharacter(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == ':';
    }

    /** Reads the character c if it comes next (after spaces). */
    private boolean tryRead(char c) {
        skipSpaces();
        if (pos < text.length() && text.charAt(pos) == c) {
            pos++;
            return true;
        }
        return false;
    }

    private void expect(char c) {
        if (!tryRead(c)) {
            throw error("expected '" + c + "'");
        }
    }

    private void skipSpaces() {
        while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
            pos++;
        }
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message + " at position " + (pos + 1) + " in '" + text + "'");
    }
}
