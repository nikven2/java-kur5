package remotelock.console;

import remotelock.lock.StatusLock;

final class ConsoleFormatter {
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String GRAY = "\u001B[90m";
    private static final String RED = "\u001B[91m";
    private static final String GREEN = "\u001B[92m";
    private static final String YELLOW = "\u001B[93m";
    private static final String BLUE = "\u001B[94m";
    private static final String CYAN = "\u001B[96m";
    private static final String WHITE = "\u001B[97m";

    private ConsoleFormatter() {
    }

    static String banner(String text) {
        return paint(text, BOLD, CYAN);
    }

    static String heading(String text) {
        return paint(text, BOLD, CYAN);
    }

    static String divider(String text) {
        return paint(text, GRAY);
    }

    static String menuItem(int number, String text) {
        return paint(number + ".", BOLD, YELLOW) + " " + text;
    }

    static String index(int number) {
        return paint(number + ".", BOLD, CYAN);
    }

    static String lockName(String name) {
        return paint(name, BOLD, WHITE);
    }

    static String status(StatusLock status) {
        return switch (status) {
            case LOCKED -> paint("заблокирован", BOLD, RED);
            case UNLOCKED -> paint("разблокирован", BOLD, GREEN);
        };
    }

    static String success(String text) {
        return paint(text, GREEN);
    }

    static String warning(String text) {
        return paint(text, YELLOW);
    }

    static String error(String text) {
        return paint(text, RED);
    }

    static String prompt(String text) {
        return paint(text, BLUE);
    }

    static String value(Object value) {
        return paint(String.valueOf(value), BOLD, WHITE);
    }

    private static String paint(String text, String... styles) {
        return String.join("", styles) + text + RESET;
    }
}
