package remotelock.console;

import java.nio.file.Path;
import java.time.Duration;

public record CommandLineOptions(
        Mode mode,
        Path inputFile,
        Path outputFile,
        Duration period) {
    private static final Duration DEFAULT_PERIOD = Duration.ofSeconds(5);

    public enum Mode {
        HELP,
        ONCE,
        WATCH,
        CSV,
        REPLACE,
        INTERACTIVE
    }

    public static CommandLineOptions parse(String[] args, Path defaultInputFile) {
        if (args == null || args.length == 0) {
            return new CommandLineOptions(Mode.HELP, null, null, null);
        }

        return switch (args[0]) {
            case "--help", "-h" -> {
                requireLength(args, 1, "Ключ help не принимает аргументы");
                yield new CommandLineOptions(Mode.HELP, null, null, null);
            }
            case "--once", "-o" -> {
                requireLength(args, 2, "Использование: --once <input-file>");
                yield new CommandLineOptions(
                        Mode.ONCE,
                        Path.of(args[1]),
                        null,
                        null);
            }
            case "--watch", "-w" -> new CommandLineOptions(
                    Mode.WATCH,
                    requiredPath(
                            args,
                            1,
                            "Использование: --watch <input-file> [--period <seconds>]"),
                    null,
                    parsePeriod(args, 2));
            case "--csv", "-c" -> new CommandLineOptions(
                    Mode.CSV,
                    requiredPath(
                            args,
                            1,
                            "Использование: --csv <input-file> <output-file> "
                                    + "[--period <seconds>]"),
                    requiredPath(
                            args,
                            2,
                            "Использование: --csv <input-file> <output-file> "
                                    + "[--period <seconds>]"),
                    parsePeriod(args, 3));
            case "--replace", "-r" -> {
                requireLength(
                        args,
                        3,
                        "Использование: --replace <source-file> <target-file>");
                yield new CommandLineOptions(
                        Mode.REPLACE,
                        Path.of(args[1]),
                        Path.of(args[2]),
                        null);
            }
            case "--interactive", "-i" -> {
                if (args.length > 2) {
                    throw new IllegalArgumentException(
                            "Использование: --interactive [input-file]");
                }
                Path inputFile = args.length == 2
                        ? Path.of(args[1])
                        : defaultInputFile;
                yield new CommandLineOptions(
                        Mode.INTERACTIVE,
                        inputFile,
                        null,
                        null);
            }
            default -> throw new IllegalArgumentException(
                    "Неизвестный ключ: " + args[0]);
        };
    }

    private static Path requiredPath(String[] args, int index, String usage) {
        if (args.length <= index) {
            throw new IllegalArgumentException(usage);
        }
        return Path.of(args[index]);
    }

    private static Duration parsePeriod(String[] args, int optionIndex) {
        if (args.length == optionIndex) {
            return DEFAULT_PERIOD;
        }
        if (args.length != optionIndex + 2
                || !("--period".equals(args[optionIndex])
                || "-p".equals(args[optionIndex]))) {
            throw new IllegalArgumentException(
                    "Период задаётся как --period <seconds>");
        }

        long seconds;
        try {
            seconds = Long.parseLong(args[optionIndex + 1]);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Период должен быть целым числом секунд", exception);
        }

        if (seconds <= 0) {
            throw new IllegalArgumentException(
                    "Период должен быть больше нуля");
        }

        return Duration.ofSeconds(seconds);
    }

    private static void requireLength(
            String[] args,
            int expectedLength,
            String message) {
        if (args.length != expectedLength) {
            throw new IllegalArgumentException(message);
        }
    }
}
