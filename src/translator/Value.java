package translator;

import java.util.Map;
import java.util.stream.Collectors;

/** Значение учебного языка, которое можно записать в TOML. */
sealed interface Value {
    String inline();

    record NumberValue(long number) implements Value {
        @Override
        public String inline() {
            return Long.toString(number);
        }
    }

    record Table(Map<String, Value> entries) implements Value {
        @Override
        public String inline() {
            return "{" + fields(", ") + "}";
        }

        String document() {
            return entries.isEmpty() ? "" : fields("\n") + "\n";
        }

        private String fields(String delimiter) {
            return entries.entrySet().stream()
                    .map(entry -> entry.getKey() + " = " + entry.getValue().inline())
                    .collect(Collectors.joining(delimiter));
        }
    }
}
