package remotelock.lock;

import java.util.Objects;
import java.util.UUID;

import remotelock.lock.key.Key;
import remotelock.lock.key.KeyFactory;
import remotelock.lock.type.barrier.BarrierLockBuilder;
import remotelock.lock.type.remotecontrol.RemoteControlLockBuilder;
import remotelock.lock.type.safe.SafeLockBuilder;

public final class LockFactory {
    private final KeyFactory keyFactory;

    public LockFactory() {
        this(new KeyFactory());
    }

    public LockFactory(KeyFactory keyFactory) {
        this.keyFactory = Objects.requireNonNull(
                keyFactory,
                "Фабрика ключей не может быть null");
    }

    public RemoteControlLockBuilder remoteControl(String name) {
        String normalizedName = requireName(name);
        return new RemoteControlLockBuilder(
                UUID.randomUUID(),
                normalizedName,
                createKey(normalizedName));
    }

    public BarrierLockBuilder barrier(String name) {
        String normalizedName = requireName(name);
        return new BarrierLockBuilder(
                UUID.randomUUID(),
                normalizedName,
                createKey(normalizedName));
    }

    public SafeLockBuilder safe(String name, String accessCode) {
        String normalizedName = requireName(name);
        return new SafeLockBuilder(
                UUID.randomUUID(),
                normalizedName,
                accessCode,
                createKey(normalizedName));
    }

    public RemoteControlLockBuilder restoreRemoteControl(
            UUID id,
            String name,
            String keyName,
            UUID keyId) {
        return new RemoteControlLockBuilder(
                requireId(id),
                requireName(name),
                restoreKey(keyName, keyId));
    }

    public BarrierLockBuilder restoreBarrier(
            UUID id,
            String name,
            String keyName,
            UUID keyId) {
        return new BarrierLockBuilder(
                requireId(id),
                requireName(name),
                restoreKey(keyName, keyId));
    }

    public SafeLockBuilder restoreSafe(
            UUID id,
            String name,
            String accessCode,
            String keyName,
            UUID keyId) {
        return new SafeLockBuilder(
                requireId(id),
                requireName(name),
                accessCode,
                restoreKey(keyName, keyId));
    }

    private Key createKey(String lockName) {
        return this.keyFactory.create("Ключ: " + lockName);
    }

    private Key restoreKey(String keyName, UUID keyId) {
        return this.keyFactory.restore(
                Objects.requireNonNull(
                        keyId,
                        "ID ключа не может быть null"),
                keyName);
    }

    private static UUID requireId(UUID id) {
        return Objects.requireNonNull(id, "ID замка не может быть null");
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Имя замка не может быть пустым");
        }

        return name.trim();
    }
}
