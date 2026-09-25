package remotelock.logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * MyLogger
 */
public class MyLogger implements Logger {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void info(Object... values) {
        System.out.println(format("INFO", values));
    }

    @Override
    public void error(Object... values) {
        System.err.println(format("ERROR", values));
    }

    private String format(String level, Object... values) {
        String message = Arrays.stream(values)
                .map(String::valueOf)
                .collect(Collectors.joining(" "));

        String time = LocalDateTime.now().format(TIME_FORMAT);

        return "[" + time + "] [" + level + "] " + message;
    }
}
