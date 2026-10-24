package remotelock.lock.type.safe;

import java.util.Objects;
import java.util.UUID;

import remotelock.lock.StatusLock;
import remotelock.lock.key.Key;

public final class SafeLockBuilder {
    private static final String DEFAULT_PROPERTY_VALUE = "Не указано";

    private final UUID id;
    private final String name;
    private final String accessCode;
    private final Key key;

    private String manufacturer = DEFAULT_PROPERTY_VALUE;
    private String model = DEFAULT_PROPERTY_VALUE;
    private String material = DEFAULT_PROPERTY_VALUE;
    private StatusLock status = StatusLock.UNLOCKED;

    public SafeLockBuilder(
            UUID id,
            String name,
            String accessCode,
            Key key) {
        this.id = Objects.requireNonNull(id, "ID замка не может быть null");
        this.name = Objects.requireNonNull(name, "Имя замка не может быть null");
        this.accessCode = accessCode;
        this.key = Objects.requireNonNull(key, "Ключ не может быть null");
    }

    public SafeLockBuilder manufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
        return this;
    }

    public SafeLockBuilder model(String model) {
        this.model = model;
        return this;
    }

    public SafeLockBuilder material(String material) {
        this.material = material;
        return this;
    }

    public SafeLockBuilder status(StatusLock status) {
        this.status = Objects.requireNonNull(
                status,
                "Состояние замка не может быть null");
        return this;
    }

    public SafeLockBuilder locked() {
        return status(StatusLock.LOCKED);
    }

    public SafeLock build() {
        SafeLock lock = new SafeLock(
                this.id,
                this.name,
                this.manufacturer,
                this.model,
                this.material,
                this.accessCode,
                this.key);

        if (this.status == StatusLock.LOCKED) {
            lock.lock(this.key);
        }

        return lock;
    }
}
