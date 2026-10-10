package remotelock.lock.key;

import java.util.Objects;
import java.util.UUID;

public final class KeyFactory {
    public Key create(String name) {
        return new Key(
                UUID.randomUUID(),
                requireName(name));
    }

    public Key restore(UUID id, String name) {
        return new Key(
                Objects.requireNonNull(id, "ID ключа не может быть null"),
                requireName(name));
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя ключа не может быть пустым");
        }

        return name.trim();
    }
}
