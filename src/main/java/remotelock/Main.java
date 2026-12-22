package remotelock;

import java.io.IOException;
import java.util.NoSuchElementException;

import remotelock.client.LockClient;
import remotelock.client.StatisticsReceiver;
import remotelock.console.*;
import remotelock.protocol.NetworkConfig;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        try {
            CommandLineOptions options = CommandLineOptions.parse(args);
            if (options.mode() == CommandLineOptions.Mode.HELP) {
                CommandLineView.printHelp();
                return;
            }
            NetworkConfig config = NetworkConfig.load();
            LockClient client = new LockClient(config);
            CommandLineView view = new CommandLineView(client);
            if (options.mode() != CommandLineOptions.Mode.REPLACE) view.selectFile(options.inputFile());
            switch (options.mode()) {
                case INTERACTIVE -> {
                    try (StatisticsReceiver receiver = new StatisticsReceiver(config)) {
                        new ConsoleMenu(client, receiver).run();
                    }
                }
                case ONCE -> view.printOnce();
                case WATCH -> view.watch(options.periodMillis());
                case CSV -> view.exportChanges(options.outputFile(), options.periodMillis());
                case REPLACE -> view.replace(options.inputFile(), options.outputFile());
                case HELP -> throw new IllegalStateException("Некорректный режим");
            }
        } catch (NoSuchElementException ignored) {
            // End of input.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            System.err.println("Ошибка клиента: " + e.getMessage());
            System.exit(1);
        }
    }
}
