package remotelock.controller;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Objects;
import java.util.HashSet;
import java.util.UUID;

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
    }

    public LockFileReadResult readInputFile() throws IOException {
        LockFileReadResult result;

        try (BufferedReader reader = Files.newBufferedReader(
                this.inputFile,
                StandardCharsets.UTF_8)) {
            result = this.fileReader.read(reader);
        }

        Lock[] locks = result.locks();
        var ids = new HashSet<UUID>();
        for (Lock lock : locks) {
            if (!ids.add(lock.id())) {
                throw new IllegalArgumentException("Повторяющийся ID замка: " + lock.id());
            }
        }
        this.catalog.replaceAll(locks);
        return result;
    }

    public void saveChanges() throws IOException {
        Path target = this.inputFile.toAbsolutePath().normalize();
        Path temporary = Files.createTempFile(target.getParent(), ".locks-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(
                    temporary, StandardCharsets.UTF_8, StandardOpenOption.TRUNCATE_EXISTING)) {
                this.fileWriter.write(writer, this.catalog.getAll());
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public void update(int index, Lock lock) throws IOException {
        Lock previous = this.catalog.get(index);
        this.catalog.replace(index, lock);

        this.changeCsvWriter.appendChanges(
                csvFile(),
                new Lock[]{previous},
                new Lock[]{lock},
                Instant.now());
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
