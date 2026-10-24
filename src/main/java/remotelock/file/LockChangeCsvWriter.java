package remotelock.file;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import remotelock.lock.Lock;
import remotelock.lock.type.barrier.BarrierLock;
import remotelock.lock.type.remotecontrol.RemoteControlLock;
import remotelock.lock.type.safe.SafeLock;

public final class LockChangeCsvWriter {
    private static final String HEADER =
            "timestamp,lock_id,lock_type,lock_name,property,old_value,new_value";

    public void reset(Path outputFile) throws IOException {
        Path path = requirePath(outputFile);

        try (BufferedWriter writer = Files.newBufferedWriter(
                path,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE)) {
            writer.write(HEADER);
            writer.newLine();
        }
    }

    public int appendChanges(
            Path outputFile,
            Lock[] previousLocks,
            Lock[] currentLocks,
            Instant timestamp) throws IOException {
        Objects.requireNonNull(
                previousLocks,
                "Предыдущий снимок не может быть null");
        Objects.requireNonNull(
                currentLocks,
                "Текущий снимок не может быть null");
        Objects.requireNonNull(timestamp, "Время не может быть null");

        Path path = requirePath(outputFile);
        boolean writeHeader = !Files.exists(path) || Files.size(path) == 0;

        Map<UUID, Lock> previous = indexById(previousLocks);
        Map<UUID, Lock> current = indexById(currentLocks);
        int changes = 0;

        try (BufferedWriter writer = Files.newBufferedWriter(
                path,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND,
                StandardOpenOption.WRITE)) {
            if (writeHeader) {
                writer.write(HEADER);
                writer.newLine();
            }

            for (var entry : current.entrySet()) {
                Lock currentLock = entry.getValue();
                Lock previousLock = previous.remove(entry.getKey());

                if (previousLock == null) {
                    changes += writeAddedLock(
                            writer,
                            timestamp,
                            currentLock);
                    continue;
                }

                changes += writeChangedProperties(
                        writer,
                        timestamp,
                        previousLock,
                        currentLock);
            }

            for (Lock removedLock : previous.values()) {
                changes += writeRemovedLock(
                        writer,
                        timestamp,
                        removedLock);
            }
        }

        return changes;
    }

    private static int writeAddedLock(
            BufferedWriter writer,
            Instant timestamp,
            Lock lock) throws IOException {
        int changes = 0;

        for (var property : properties(lock).entrySet()) {
            writeRow(
                    writer,
                    timestamp,
                    lock,
                    property.getKey(),
                    "",
                    property.getValue());
            changes++;
        }

        return changes;
    }

    private static int writeRemovedLock(
            BufferedWriter writer,
            Instant timestamp,
            Lock lock) throws IOException {
        int changes = 0;

        for (var property : properties(lock).entrySet()) {
            writeRow(
                    writer,
                    timestamp,
                    lock,
                    property.getKey(),
                    property.getValue(),
                    "");
            changes++;
        }

        return changes;
    }

    private static int writeChangedProperties(
            BufferedWriter writer,
            Instant timestamp,
            Lock previous,
            Lock current) throws IOException {
        Map<String, String> oldProperties = properties(previous);
        Map<String, String> newProperties = properties(current);
        int changes = 0;

        for (var property : newProperties.entrySet()) {
            String oldValue = oldProperties.remove(property.getKey());
            String newValue = property.getValue();

            if (!Objects.equals(oldValue, newValue)) {
                writeRow(
                        writer,
                        timestamp,
                        current,
                        property.getKey(),
                        oldValue,
                        newValue);
                changes++;
            }
        }

        for (var removed : oldProperties.entrySet()) {
            writeRow(
                    writer,
                    timestamp,
                    previous,
                    removed.getKey(),
                    removed.getValue(),
                    "");
            changes++;
        }

        return changes;
    }

    private static Map<UUID, Lock> indexById(Lock[] locks) {
        Map<UUID, Lock> indexed = new LinkedHashMap<>();

        for (Lock lock : locks) {
            if (indexed.putIfAbsent(lock.id(), lock) != null) {
                throw new IllegalArgumentException(
                        "Повторяющийся ID замка: " + lock.id());
            }
        }

        return indexed;
    }

    private static Map<String, String> properties(Lock lock) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("type", lock.getClass().getSimpleName());
        values.put("name", lock.name());
        values.put("status", lock.status().name());
        values.put("manufacturer", lock.manufacturer());
        values.put("model", lock.model());
        values.put("material", lock.material());
        values.put("key.id", lock.key().id().toString());
        values.put("key.name", lock.key().name());

        if (lock instanceof RemoteControlLock remoteLock) {
            values.put(
                    "remoteControlEnabled",
                    Boolean.toString(remoteLock.remoteControlEnabled()));
            values.put(
                    "autoLockEnabled",
                    Boolean.toString(remoteLock.autoLockEnabled()));
            values.put(
                    "batteryLevel",
                    Integer.toString(remoteLock.batteryLevel()));
            values.put(
                    "signalLevel",
                    Integer.toString(remoteLock.signalLevel()));
            values.put(
                    "remoteOperationsCount",
                    Integer.toString(remoteLock.remoteOperationsCount()));
        } else if (lock instanceof BarrierLock barrierLock) {
            values.put(
                    "automaticModeEnabled",
                    Boolean.toString(barrierLock.automaticModeEnabled()));
            values.put(
                    "vehicleDetected",
                    Boolean.toString(barrierLock.vehicleDetected()));
            values.put(
                    "obstacleDetected",
                    Boolean.toString(barrierLock.obstacleDetected()));
            values.put(
                    "motorTemperature",
                    Integer.toString(barrierLock.motorTemperature()));
            values.put(
                    "passageCount",
                    Integer.toString(barrierLock.passageCount()));
        } else if (lock instanceof SafeLock safeLock) {
            values.put("code", safeLock.accessCode());
            values.put(
                    "alarmEnabled",
                    Boolean.toString(safeLock.alarmEnabled()));
            values.put(
                    "blocked",
                    Boolean.toString(safeLock.blocked()));
            values.put(
                    "failedAttempts",
                    Integer.toString(safeLock.failedAttempts()));
            values.put(
                    "vibrationLevel",
                    Integer.toString(safeLock.vibrationLevel()));
        }

        return values;
    }

    private static void writeRow(
            BufferedWriter writer,
            Instant timestamp,
            Lock lock,
            String property,
            String oldValue,
            String newValue) throws IOException {
        writer.write(csv(timestamp.toString()));
        writer.write(',');
        writer.write(csv(lock.id().toString()));
        writer.write(',');
        writer.write(csv(lock.getClass().getSimpleName()));
        writer.write(',');
        writer.write(csv(lock.name()));
        writer.write(',');
        writer.write(csv(property));
        writer.write(',');
        writer.write(csv(oldValue));
        writer.write(',');
        writer.write(csv(newValue));
        writer.newLine();
    }

    private static String csv(String value) {
        String normalized = value == null ? "" : value;
        return "\"" + normalized.replace("\"", "\"\"") + "\"";
    }

    private static Path requirePath(Path path) {
        return Objects.requireNonNull(
                path,
                "CSV файл не может быть null")
                .toAbsolutePath()
                .normalize();
    }
}
