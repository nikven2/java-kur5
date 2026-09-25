package remotelock.console;

import java.util.Scanner;

final class ConsoleInput {
    private final Scanner scanner = new Scanner(System.in);

    int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(ConsoleFormatter.prompt(prompt));
            String value = this.scanner.nextLine().trim();

            try {
                int number = Integer.parseInt(value);

                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // Сообщение об ошибке выводится ниже для всех некорректных значений.
            }

            System.out.println(ConsoleFormatter.error(
                    "Введите целое число от " + min + " до " + max + "."));
        }
    }

    String readRequiredString(String prompt) {
        while (true) {
            System.out.print(ConsoleFormatter.prompt(prompt));
            String value = this.scanner.nextLine().trim();

            if (!value.isEmpty()) {
                return value;
            }

            System.out.println(ConsoleFormatter.error("Значение не может быть пустым."));
        }
    }
}
