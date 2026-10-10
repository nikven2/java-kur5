package remotelock.lock.type.barrier;

import java.util.Objects;

import remotelock.lock.key.Key;
import remotelock.lock.key.KeyFactory;

public final class BarrierLockFactory {
    private final KeyFactory keyFactory;

    public BarrierLockFactory() {
        this(new KeyFactory());
    }

    public BarrierLockFactory(KeyFactory keyFactory) {
        this.keyFactory = Objects.requireNonNull(
                keyFactory,
                "Фабрика ключей не может быть null");
    }

    public BarrierLockBuilder builder(String name) {
        String normalizedName = requireName(name);
        Key key = this.keyFactory.create("Ключ: " + normalizedName);

        return new BarrierLockBuilder(normalizedName, key);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя замка не может быть пустым");
        }

        return name.trim();
    }
}
