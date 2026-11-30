package translator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Запускает транслятор из командной строки. */
public final class Main {
    private static final int ARGUMENT_COUNT = 2;
    private static final int FAILURE = 1;

    private Main() {
    }

    /**
     * Читает конфигурацию и выводит результат в формате TOML.
     *
     * @param args ключ --input и путь к входному файлу
     */
    public static void main(String[] args) {
        try {
            if (args.length != ARGUMENT_COUNT || !args[0].equals("--input")) {
                throw new IllegalArgumentException("Использование: bash run.sh --input ФАЙЛ");
            }
            String source = Files.readString(Path.of(args[1]));
            System.out.print(new Parser(source).translate());
        } catch (IOException | IllegalArgumentException error) {
            System.err.println("Ошибка: " + error.getMessage());
            System.exit(FAILURE);
        }
    }
}
