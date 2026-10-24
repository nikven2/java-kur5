package remotelock.file;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.Objects;

import remotelock.lock.Lock;
import remotelock.lock.type.barrier.BarrierLock;
import remotelock.lock.type.remotecontrol.RemoteControlLock;
import remotelock.lock.type.safe.SafeLock;

public final class LockFileWriter {
    public void write(Writer destination, Lock[] locks) throws IOException {
        Objects.requireNonNull(
                destination,
                "Поток записи не может быть null");
        Objects.requireNonNull(locks, "Замки не могут быть null");

        BufferedWriter writer = destination instanceof BufferedWriter buffered
                ? buffered
                : new BufferedWriter(destination);

        for (int index = 0; index < locks.length; index++) {
            writeLock(writer, locks[index]);

            if (index < locks.length - 1) {
                writer.newLine();
            }
        }

        writer.flush();
    }

    private static void writeLock(
            BufferedWriter writer,
            Lock lock) throws IOException {
        Objects.requireNonNull(lock, "Замок не может быть null");

        writer.write("== " + lock.getClass().getSimpleName());
        writer.newLine();

        writeField(writer, "id", lock.id().toString());
        writeField(writer, "name", lock.name());
        writeField(writer, "key.name", lock.key().name());
        writeField(writer, "key.id", lock.key().id().toString());
        writeField(writer, "manufacturer", lock.manufacturer());
        writeField(writer, "model", lock.model());
        writeField(writer, "material", lock.material());
        writeField(writer, "status", lock.status().name());

        if (lock instanceof RemoteControlLock remoteLock) {
            writeField(
                    writer,
                    "remote_control_enabled",
                    Boolean.toString(remoteLock.remoteControlEnabled()));
            writeField(
                    writer,
                    "auto_lock_enabled",
                    Boolean.toString(remoteLock.autoLockEnabled()));
            return;
        }

        if (lock instanceof BarrierLock barrierLock) {
            writeField(
                    writer,
                    "automatic_mode_enabled",
                    Boolean.toString(barrierLock.automaticModeEnabled()));
            return;
        }

        if (lock instanceof SafeLock safeLock) {
            writeField(writer, "code", safeLock.accessCode());
            writeField(
                    writer,
                    "alarm_enabled",
                    Boolean.toString(safeLock.alarmEnabled()));
        }
    }

    private static void writeField(
            BufferedWriter writer,
            String name,
            String value) throws IOException {
        writer.write(name);
        writer.write(": ");
        writer.write(value);
        writer.write(',');
        writer.newLine();
    }
}
