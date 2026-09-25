package remotelock.logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * MyLogger
 */
public class MyLogger implements Logger {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Path LOG_FILE = Paths.get("remote-locks-logs.java");

    @Override
    public void info(Object... values) {
        write("INFO", values);
    }

    @Override
    public void error(Object... values) {
        write("ERROR", values);
    }

    private void write(String level, Object... values) {
        String line = format(level, values);

        // Пишем в файл
        try {
            Files.writeString(
                    LOG_FILE,
                    line + System.lineSeparator(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Не удалось записать лог в файл: " + e.getMessage());
        }
    }

    private String format(String level, Object... values) {
        String message = Arrays.stream(values)
                .map(String::valueOf)
                .collect(Collectors.joining(" "));

        String time = LocalDateTime.now().format(TIME_FORMAT);

        return "[" + time + "] [" + level + "] " + message;
    }
}
