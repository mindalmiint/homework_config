package translator;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Выделяет лексемы и отслеживает их положение во входном тексте. */
final class Lexer {
    private static final Pattern TOKEN = Pattern.compile(
            ";[^\\r\\n]*|\\s+|0[oO][0-7]+|[0-9]+|[a-z]+|\\^\\{|.",
            Pattern.DOTALL
    );

    private final Matcher matcher;
    private String token;
    private int line = 1;
    private int column = 1;
    private int nextLine = line;
    private int nextColumn = column;

    Lexer(String source) {
        String normalized = source.replace("\r\n", "\n").replace('\r', '\n');
        matcher = TOKEN.matcher(normalized);
        advance();
    }

    String peek() {
        return token;
    }

    String take() {
        String previous = token;
        advance();
        return previous;
    }

    boolean accept(String expected) {
        if (!token.equals(expected)) {
            return false;
        }
        take();
        return true;
    }

    void expect(String expected) {
        if (!accept(expected)) {
            throw error("ожидается «" + expected + "»");
        }
    }

    IllegalArgumentException error(String message) {
        return new IllegalArgumentException(line + ":" + column + ": " + message);
    }

    private void advance() {
        while (matcher.find()) {
            line = nextLine;
            column = nextColumn;
            token = matcher.group();
            token.chars().forEach(this::count);
            if (!token.isBlank() && !token.startsWith(";")) {
                return;
            }
        }
        line = nextLine;
        column = nextColumn;
        token = "";
    }

    private void count(int character) {
        if (character == '\n') {
            nextLine++;
            nextColumn = 1;
        } else {
            nextColumn++;
        }
    }
}