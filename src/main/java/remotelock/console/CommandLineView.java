package remotelock.console;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

import remotelock.client.LockClient;
import remotelock.protocol.*;

public final class CommandLineView {
    private final LockClient client;

    public CommandLineView(LockClient client) {
        this.client = client;
    }

    public void selectFile(String file) throws IOException {
        if (file != null) printMessage(Request.of(Command.RELOAD, null, file));
    }

    public void printOnce() throws IOException {
        var locks = ConsoleMenu.require(client.request(Request.of(Command.LIST, null))).locks();
        if (locks.isEmpty()) System.out.println("Объекты не найдены");
        else locks.forEach(ConsoleMenu::printDetails);
    }

    public void watch(long period) throws IOException, InterruptedException {
        while (!Thread.currentThread().isInterrupted()) {
            System.out.println("Состояние на " + Instant.now());
            printOnce();
            Thread.sleep(period);
        }
    }

    public void exportChanges(String output, long period) throws IOException, InterruptedException {
        UUID session = UUID.fromString(ConsoleMenu.require(
                client.request(Request.of(Command.CSV_BEGIN, null, output))).message());
        Thread hook = new Thread(() -> endExport(session));
        Runtime.getRuntime().addShutdownHook(hook);
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(period);
                printMessage(Request.of(Command.CSV_SAMPLE, session));
            }
        } finally {
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException ignored) {
                // Shutdown has already started.
            }
            endExport(session);
        }
    }

    private void endExport(UUID session) {
        try {
            client.request(Request.of(Command.CSV_END, session));
        } catch (IOException e) {
            System.err.println("Не удалось закрыть экспорт: " + e.getMessage());
        }
    }

    public void replace(String source, String target) throws IOException {
        printMessage(Request.of(Command.REPLACE_FILE, null, source, target));
    }

    private void printMessage(Request request) throws IOException {
        System.out.println(ConsoleMenu.require(client.request(request)).message());
    }

    public static void printHelp() {
        System.out.println("""
                Использование: java -jar target/remotelock-1.0-SNAPSHOT.jar <режим>
                  -i, --interactive [input-file]
                  -o, --once [input-file]
                  -w, --watch [input-file] [-p seconds]
                  -c, --csv <input-file> <output-file> [-p seconds]
                  -r, --replace <source-file> <target-file>
                  -h, --help
                Файлы находятся на сервере. Период по умолчанию: 5 секунд.
                Если input-file указан, сервер явно загружает его один раз.
                """);
    }
}
