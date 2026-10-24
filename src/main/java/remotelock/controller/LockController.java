package remotelock.controller;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Objects;

import remotelock.catalog.LockCatalog;
import remotelock.file.LockChangeCsvWriter;
import remotelock.file.LockFileReadResult;
import remotelock.file.LockFileReader;
import remotelock.file.LockFileWriter;
import remotelock.lock.Lock;
import remotelock.lock.LockFactory;
import remotelock.lock.StatusLock;
import remotelock.lock.type.barrier.BarrierLockBuilder;
import remotelock.lock.type.remotecontrol.RemoteControlLockBuilder;
import remotelock.lock.type.safe.SafeLockBuilder;

public final class LockController {
    private final LockCatalog catalog;
    private final LockFactory lockFactory;
    private final LockFileReader fileReader;
    private final LockFileWriter fileWriter;
    private final LockChangeCsvWriter changeCsvWriter;

    private Path inputFile;
    private Lock[] savedSnapshot;

    public LockController(
            LockCatalog catalog,
            LockFactory lockFactory,
            Path inputFile) {
        this.catalog = Objects.requireNonNull(
                catalog,
                "Каталог не может быть null");
        this.lockFactory = Objects.requireNonNull(
                lockFactory,
                "Фабрика замков не может быть null");
        this.fileReader = new LockFileReader(lockFactory);
        this.fileWriter = new LockFileWriter();
        this.changeCsvWriter = new LockChangeCsvWriter();
        this.inputFile = Objects.requireNonNull(
                inputFile,
                "Имя файла не может быть null");
        this.savedSnapshot = this.catalog.getAll();
    }

    public LockFileReadResult readInputFile() throws IOException {
        LockFileReadResult result;

        try (BufferedReader reader = Files.newBufferedReader(
                this.inputFile,
                StandardCharsets.UTF_8)) {
            result = this.fileReader.read(reader);
        }

        this.catalog.replaceAll(result.locks());
        this.savedSnapshot = this.catalog.getAll();
        return result;
    }

    public int saveChanges() throws IOException {
        Lock[] current = this.catalog.getAll();

        try (BufferedWriter writer = Files.newBufferedWriter(
                this.inputFile,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE)) {
            this.fileWriter.write(writer, current);
        }

        int changes = this.changeCsvWriter.appendChanges(
                csvFile(),
                this.savedSnapshot,
                current,
                Instant.now());

        this.savedSnapshot = current;
        return changes;
    }

    public void changeInputFile(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "Имя файла не может быть пустым");
        }

        this.inputFile = Path.of(fileName.trim()).normalize();
    }

    public Path inputFile() {
        return this.inputFile;
    }

    public Path csvFile() {
        Path parent = this.inputFile.getParent();
        return parent == null
                ? Path.of("changes.csv")
                : parent.resolve("changes.csv");
    }

    public RemoteControlLockBuilder remoteControl(String name) {
        return this.lockFactory.remoteControl(name);
    }

    public BarrierLockBuilder barrier(String name) {
        return this.lockFactory.barrier(name);
    }

    public SafeLockBuilder safe(String name, String accessCode) {
        return this.lockFactory.safe(name, accessCode);
    }

    public LockController add(Lock lock) {
        this.catalog.add(lock);
        return this;
    }

    public LockController delete(int index) {
        this.catalog.delete(index);
        return this;
    }

    public LockController replace(int index, Lock lock) {
        this.catalog.replace(index, lock);
        return this;
    }

    public Lock[] getAll() {
        return this.catalog.getAll();
    }

    public Lock get(int index) {
        return this.catalog.get(index);
    }

    public int size() {
        return this.catalog.size();
    }

    public int countByStatus(StatusLock status) {
        return this.catalog.countByStatus(status);
    }
}
