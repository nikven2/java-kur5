package remotelock.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Objects;

import remotelock.file.LockChangeCsvWriter;
import remotelock.file.LockFileReader;
import remotelock.lock.Lock;
import remotelock.lock.LockFactory;

public final class FileMonitoringController {
    private final LockFileReader fileReader;
    private final LockChangeCsvWriter changeCsvWriter;

    public FileMonitoringController(LockFactory lockFactory) {
        this.fileReader = new LockFileReader(
                Objects.requireNonNull(
                        lockFactory,
                        "Фабрика замков не может быть null"));
        this.changeCsvWriter = new LockChangeCsvWriter();
    }

    public Lock[] readLocks(Path inputFile) throws IOException {
        Path path = requirePath(inputFile, "Файл чтения");

        try (BufferedReader reader = Files.newBufferedReader(
                path,
                StandardCharsets.UTF_8)) {
            return this.fileReader.read(reader).locks();
        }
    }

    public void resetCsv(Path outputFile) throws IOException {
        this.changeCsvWriter.reset(
                requirePath(outputFile, "CSV файл"));
    }

    public int appendCsvChanges(
            Path outputFile,
            Lock[] previous,
            Lock[] current) throws IOException {
        return this.changeCsvWriter.appendChanges(
                requirePath(outputFile, "CSV файл"),
                previous,
                current,
                Instant.now());
    }

    public void replaceFile(
            Path sourceFile,
            Path targetFile) throws IOException {
        Path source = requirePath(sourceFile, "Исходный файл");
        Path target = requirePath(targetFile, "Целевой файл");

        if (source.equals(target)) {
            throw new IllegalArgumentException(
                    "Исходный и целевой файл должны отличаться");
        }

        Files.copy(
                source,
                target,
                StandardCopyOption.REPLACE_EXISTING);
    }

    private static Path requirePath(Path path, String fieldName) {
        return Objects.requireNonNull(
                path,
                fieldName + " не может быть null")
                .toAbsolutePath()
                .normalize();
    }
}
