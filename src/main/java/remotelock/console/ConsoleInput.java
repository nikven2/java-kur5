package remotelock.console;

import java.util.Scanner;

final class ConsoleInput {
    private final Scanner scanner = new Scanner(System.in);

    int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String value = this.scanner.nextLine().trim();

            try {
                int number = Integer.parseInt(value);

                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // Сообщение об ошибке выводится ниже для всех некорректных значений.
            }

            System.out.printf("Введите целое число от %d до %d.%n", min, max);
        }
    }

    String readRequiredString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = this.scanner.nextLine().trim();

            if (!value.isEmpty()) {
                return value;
            }

            System.out.println("Значение не может быть пустым.");
        }
    }
}
