package remotelock.lock.type.safe;

import java.util.Objects;
import java.util.UUID;

import remotelock.lock.key.Key;
import remotelock.lock.key.KeyFactory;

public final class SafeLockFactory {
    private final KeyFactory keyFactory;

    public SafeLockFactory() {
        this(new KeyFactory());
    }

    public SafeLockFactory(KeyFactory keyFactory) {
        this.keyFactory = Objects.requireNonNull(
                keyFactory,
                "Фабрика ключей не может быть null");
    }

    public SafeLockBuilder builder(String name, String accessCode) {
        String normalizedName = requireName(name);
        Key key = this.keyFactory.create("Ключ: " + normalizedName);
        return new SafeLockBuilder(normalizedName, accessCode, key);
    }

    public SafeLockBuilder restoreBuilder(
            String name,
            String accessCode,
            String keyName,
            UUID keyId) {
        String normalizedName = requireName(name);
        Key key = this.keyFactory.restore(
                Objects.requireNonNull(keyId, "ID ключа не может быть null"),
                keyName);
        return new SafeLockBuilder(normalizedName, accessCode, key);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя замка не может быть пустым");
        }

        return name.trim();
    }
}
