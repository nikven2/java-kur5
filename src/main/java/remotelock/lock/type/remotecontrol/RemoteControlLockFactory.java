package remotelock.lock.type.remotecontrol;

import java.util.Objects;
import java.util.UUID;

import remotelock.lock.key.Key;
import remotelock.lock.key.KeyFactory;

public final class RemoteControlLockFactory {
    private final KeyFactory keyFactory;

    public RemoteControlLockFactory() {
        this(new KeyFactory());
    }

    public RemoteControlLockFactory(KeyFactory keyFactory) {
        this.keyFactory = Objects.requireNonNull(
                keyFactory,
                "Фабрика ключей не может быть null");
    }

    public RemoteControlLockBuilder builder(String name) {
        String normalizedName = requireName(name);
        Key key = this.keyFactory.create("Ключ: " + normalizedName);
        return new RemoteControlLockBuilder(normalizedName, key);
    }

    public RemoteControlLockBuilder restoreBuilder(
            String name,
            String keyName,
            UUID keyId) {
        String normalizedName = requireName(name);
        Key key = this.keyFactory.restore(
                Objects.requireNonNull(keyId, "ID ключа не может быть null"),
                keyName);
        return new RemoteControlLockBuilder(normalizedName, key);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя замка не может быть пустым");
        }

        return name.trim();
    }
}
