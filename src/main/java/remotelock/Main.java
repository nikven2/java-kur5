package remotelock;

import java.io.IOException;
import java.nio.file.Path;

import remotelock.catalog.ArrayLockCatalog;
import remotelock.console.CommandLineOptions;
import remotelock.console.CommandLineView;
import remotelock.console.ConsoleMenu;
import remotelock.controller.FileMonitoringController;
import remotelock.controller.LockController;
import remotelock.lock.LockFactory;

public final class Main {
    private static final Path DEFAULT_INPUT_FILE = Path.of("data/locks.txt");

    private Main() {
    }

    public static void main(String[] args) {
        try {
            CommandLineOptions options = CommandLineOptions.parse(
                    args,
                    DEFAULT_INPUT_FILE);
            LockFactory lockFactory = new LockFactory();

            switch (options.mode()) {
                case HELP -> CommandLineView.printHelp();
                case INTERACTIVE -> runInteractive(
                        lockFactory,
                        options.inputFile());
                case ONCE, WATCH, CSV, REPLACE ->
                        runCommandLineMode(options, lockFactory);
            }
        } catch (IllegalArgumentException exception) {
            System.err.println(
                    "Ошибка аргументов: " + exception.getMessage());
            System.err.println();
            CommandLineView.printHelp();
        } catch (IOException exception) {
            System.err.println(
                    "Ошибка работы с файлом: " + exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private static void runInteractive(
            LockFactory lockFactory,
            Path inputFile) {
        LockController controller = new LockController(
                new ArrayLockCatalog(),
                lockFactory,
                inputFile);

        new ConsoleMenu(controller).run();
    }

    private static void runCommandLineMode(
            CommandLineOptions options,
            LockFactory lockFactory)
            throws IOException, InterruptedException {
        CommandLineView view = new CommandLineView(
                new FileMonitoringController(lockFactory));

        switch (options.mode()) {
            case ONCE -> view.printOnce(options.inputFile());
            case WATCH -> view.watch(
                    options.inputFile(),
                    options.period());
            case CSV -> view.exportChangesToCsv(
                    options.inputFile(),
                    options.outputFile(),
                    options.period());
            case REPLACE -> view.replaceFile(
                    options.inputFile(),
                    options.outputFile());
            case HELP, INTERACTIVE -> throw new IllegalStateException(
                    "Некорректный режим командной строки");
        }
    }
}
