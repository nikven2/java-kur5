package remotelock.console;

import java.util.Arrays;

public record CommandLineOptions(Mode mode, String inputFile, String outputFile, long periodMillis) {
    public enum Mode { HELP, INTERACTIVE, ONCE, WATCH, CSV, REPLACE }

    public static CommandLineOptions parse(String[] raw) {
        if (raw.length == 0) return new CommandLineOptions(Mode.INTERACTIVE, null, null, 0);
        Mode mode = switch (raw[0]) {
            case "-h", "--help" -> Mode.HELP;
            case "-i", "--interactive" -> Mode.INTERACTIVE;
            case "-o", "--once" -> Mode.ONCE;
            case "-w", "--watch" -> Mode.WATCH;
            case "-c", "--csv" -> Mode.CSV;
            case "-r", "--replace" -> Mode.REPLACE;
            default -> throw new IllegalArgumentException("Неизвестный режим: " + raw[0]);
        };
        String[] args = Arrays.copyOfRange(raw, 1, raw.length);
        long period = 5000;
        if ((mode == Mode.WATCH || mode == Mode.CSV) && args.length >= 2 &&
                (args[args.length - 2].equals("-p") || args[args.length - 2].equals("--period"))) {
            long seconds = Long.parseLong(args[args.length - 1]);
            if (seconds < 1 || seconds > 3600) throw new IllegalArgumentException("Период: 1–3600 секунд");
            period = seconds * 1000;
            args = Arrays.copyOf(args, args.length - 2);
        }
        boolean valid = switch (mode) {
            case HELP -> args.length == 0;
            case INTERACTIVE, ONCE, WATCH -> args.length <= 1;
            case REPLACE, CSV -> args.length == 2;
        };
        if (!valid) throw new IllegalArgumentException("Неверные аргументы; используйте -h");
        if (Arrays.stream(args).anyMatch(a -> a.startsWith("-") || a.isBlank())) {
            throw new IllegalArgumentException("Неверное имя серверного файла");
        }
        return new CommandLineOptions(mode, args.length > 0 ? args[0] : null,
                args.length > 1 ? args[1] : null, period);
    }
}
