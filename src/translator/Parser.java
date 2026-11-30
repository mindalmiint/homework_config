package translator;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Разбирает конфигурацию и вычисляет константные выражения. */
final class Parser {
    private static final int OCTAL = 8;
    private static final int DECIMAL = 10;
    private static final int PREFIX_LENGTH = 2;
    private static final long ZERO = 0;
    private static final long NEGATIVE_ONE = -1;

    private final Map<String, Value> constants = new HashMap<>();
    private final Lexer input;

    Parser(String source) {
        input = new Lexer(source);
    }

    String translate() {
        while (true) {
            String identifier = name();
            if (identifier.equals("table") && input.peek().equals("(")) {
                Value.Table root = table();
                if (!input.peek().isEmpty()) {
                    throw input.error("лишний текст после корневого словаря");
                }
                return root.document();
            }
            input.expect(":");
            if (constants.containsKey(identifier)) {
                throw input.error("повторное объявление " + identifier);
            }
            constants.put(identifier, value());
        }
    }

    private String name() {
        if (!input.peek().matches("[a-z]+")) {
            throw input.error("ожидается имя из строчных латинских букв");
        }
        return input.take();
    }

    private Value.Table table() {
        input.expect("(");
        input.expect("[");
        Map<String, Value> entries = new LinkedHashMap<>();
        if (!input.peek().equals("]")) {
            do {
                String key = name();
                input.expect("=");
                if (entries.containsKey(key)) {
                    throw input.error("повтор ключа " + key);
                }
                entries.put(key, value());
            } while (input.accept(","));
        }
        input.expect("]");
        input.expect(")");
        return new Value.Table(entries);
    }

    private Value value() {
        if (input.accept("table")) {
            return table();
        }
        if (input.accept("^{")) {
            return expression();
        }
        if (input.peek().matches("0[oO][0-7]+")) {
            String digits = input.peek().substring(PREFIX_LENGTH);
            return literal(digits, OCTAL);
        }
        throw input.error("ожидается восьмеричное число, словарь или выражение");
    }

    private Value literal(String digits, int radix) {
        try {
            long number = Long.parseLong(digits, radix);
            input.take();
            return new Value.NumberValue(number);
        } catch (NumberFormatException error) {
            throw input.error("число вне диапазона long");
        }
    }

    private Value expression() {
        String operator = input.peek();
        if (!operator.matches("[+*/-]|sqrt|mod")) {
            if (!constants.containsKey(operator)) {
                throw input.error("неизвестная операция или константа «" + operator + "»");
            }
            Value result = constants.get(input.take());
            input.expect("}");
            return result;
        }

        input.take();
        if (input.peek().equals("}") && constants.containsKey(operator)) {
            input.take();
            return constants.get(operator);
        }

        long left = operand();
        try {
            long result = operator.equals("sqrt") ? squareRoot(left) : binary(operator, left, operand());
            input.expect("}");
            return new Value.NumberValue(result);
        } catch (ArithmeticException error) {
            throw input.error("арифметическая ошибка: " + error.getMessage());
        }
    }

    private long operand() {
        String token = input.peek();
        Value result;
        if (constants.containsKey(token)) {
            result = constants.get(input.take());
        } else if (token.matches("[0-9]+")) {
            result = literal(token, DECIMAL);
        } else {
            result = value();
        }
        if (result instanceof Value.NumberValue number) {
            return number.number();
        }
        throw input.error("операнд должен быть числом");
    }

    private long binary(String operator, long left, long right) {
        return switch (operator) {
            case "+" -> Math.addExact(left, right);
            case "-" -> Math.subtractExact(left, right);
            case "*" -> Math.multiplyExact(left, right);
            case "/" -> divide(left, right);
            case "mod" -> left % right;
            default -> throw input.error("неизвестная операция");
        };
    }

    private long divide(long left, long right) {
        if (left == Long.MIN_VALUE && right == NEGATIVE_ONE) {
            throw new ArithmeticException("переполнение при делении");
        }
        return left / right;
    }

    private long squareRoot(long number) {
        if (number < ZERO) {
            throw new ArithmeticException("корень из отрицательного числа");
        }
        return BigInteger.valueOf(number).sqrt().longValueExact();
    }
}