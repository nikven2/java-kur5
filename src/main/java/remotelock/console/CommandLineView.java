package remotelock.console;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

import remotelock.controller.FileMonitoringController;
import remotelock.lock.Lock;

public final class CommandLineView {
    private final FileMonitoringController controller;

    public CommandLineView(FileMonitoringController controller) {
        if (controller == null) {
            throw new IllegalArgumentException(
                    "Контроллер не может быть null");
        }

        this.controller = controller;
    }

    public void printOnce(Path inputFile) throws IOException {
        printLocks(this.controller.readLocks(inputFile));
    }

    public void watch(
            Path inputFile,
            Duration period) throws IOException, InterruptedException {
        while (!Thread.currentThread().isInterrupted()) {
            System.out.println("Состояние на " + Instant.now());
            printLocks(this.controller.readLocks(inputFile));
            System.out.println();
            Thread.sleep(period.toMillis());
        }
    }

    public void exportChangesToCsv(
            Path inputFile,
            Path outputFile,
            Duration period) throws IOException, InterruptedException {
        requireDifferentFiles(inputFile, outputFile);

        Lock[] previous = this.controller.readLocks(inputFile);
        this.controller.resetCsv(outputFile);

        while (!Thread.currentThread().isInterrupted()) {
            Thread.sleep(period.toMillis());

            Lock[] current = this.controller.readLocks(inputFile);
            int changes = this.controller.appendCsvChanges(
                    outputFile,
                    previous,
                    current);

            if (changes > 0) {
                System.out.println(
                        "Записано изменений: " + changes);
            }

            previous = current;
        }
    }

    public void replaceFile(
            Path sourceFile,
            Path targetFile) throws IOException {
        this.controller.replaceFile(sourceFile, targetFile);
        System.out.println(
                "Файл "
                        + targetFile
                        + " заменён содержимым "
                        + sourceFile);
    }

    public static void printHelp() {
        System.out.println("Использование:");
        System.out.println(
                "  java -jar target/remotelock-1.0-SNAPSHOT.jar <режим>");
        System.out.println();
        System.out.println("  --once, -o <input-file>");
        System.out.println(
                "      Разово вывести состояния объектов из файла.");
        System.out.println(
                "  --watch, -w <input-file> [--period, -p <seconds>]");
        System.out.println(
                "      Периодически перечитывать файл и выводить состояния.");
        System.out.println(
                "  --csv, -c <input-file> <output-file> "
                        + "[--period, -p <seconds>]");
        System.out.println(
                "      Периодически логировать изменения свойств в CSV.");
        System.out.println(
                "  --replace, -r <source-file> <target-file>");
        System.out.println(
                "      Заменить целевой файл содержимым исходного.");
        System.out.println("  --interactive, -i [input-file]");
        System.out.println(
                "      Запустить интерактивный режим ЛР4/ЛР5.");
        System.out.println("  --help, -h");
        System.out.println("      Показать эту справку.");
        System.out.println();
        System.out.println("Период по умолчанию: 5 секунд.");
    }

    private static void printLocks(Lock[] locks) {
        if (locks.length == 0) {
            System.out.println("Объекты не найдены.");
            return;
        }

        for (Lock lock : locks) {
            System.out.println(
                    lock.getClass().getSimpleName()
                            + ": "
                            + lock.checkState());
        }
    }

    private static void requireDifferentFiles(
            Path inputFile,
            Path outputFile) {
        Path input = inputFile.toAbsolutePath().normalize();
        Path output = outputFile.toAbsolutePath().normalize();

        if (input.equals(output)) {
            throw new IllegalArgumentException(
                    "CSV файл должен отличаться от исходного файла");
        }
    }
}
