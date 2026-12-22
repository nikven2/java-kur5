package remotelock;

import java.io.IOException;
import java.util.NoSuchElementException;

import remotelock.client.LockClient;
import remotelock.console.ConsoleMenu;
import remotelock.protocol.*;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        try {
            if (args.length == 1 && (args[0].equals("-h") || args[0].equals("--help"))) {
                System.out.println("Использование: -i (интерактивно), -o (разовый вывод), -h (справка)");
                return;
            }
            LockClient client = new LockClient(NetworkConfig.load());
            if (args.length == 0 || (args.length == 1 && (args[0].equals("-i") || args[0].equals("--interactive")))) {
                new ConsoleMenu(client).run();
            } else if (args.length == 1 && (args[0].equals("-o") || args[0].equals("--once"))) {
                ConsoleMenu.require(client.request(Request.of(Command.LIST, null)))
                        .locks().forEach(ConsoleMenu::printDetails);
            } else {
                throw new IllegalArgumentException("Неизвестный режим; используйте -h");
            }
        } catch (NoSuchElementException ignored) {
            // End of input.
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            System.err.println("Ошибка клиента: " + e.getMessage());
            System.exit(1);
        }
    }
}
