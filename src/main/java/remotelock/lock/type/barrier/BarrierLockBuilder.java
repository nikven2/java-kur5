package remotelock.lock.type.barrier;

import java.util.Objects;
import java.util.UUID;

import remotelock.lock.StatusLock;
import remotelock.lock.key.Key;

public final class BarrierLockBuilder {
    private static final String DEFAULT_PROPERTY_VALUE = "Не указано";

    private final UUID id;
    private final String name;
    private final Key key;

    private String manufacturer = DEFAULT_PROPERTY_VALUE;
    private String model = DEFAULT_PROPERTY_VALUE;
    private String material = DEFAULT_PROPERTY_VALUE;
    private StatusLock status = StatusLock.UNLOCKED;

    public BarrierLockBuilder(UUID id, String name, Key key) {
        this.id = Objects.requireNonNull(id, "ID замка не может быть null");
        this.name = Objects.requireNonNull(name, "Имя замка не может быть null");
        this.key = Objects.requireNonNull(key, "Ключ не может быть null");
    }

    public BarrierLockBuilder manufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
        return this;
    }

    public BarrierLockBuilder model(String model) {
        this.model = model;
        return this;
    }

    public BarrierLockBuilder material(String material) {
        this.material = material;
        return this;
    }

    public BarrierLockBuilder status(StatusLock status) {
        this.status = Objects.requireNonNull(
                status,
                "Состояние замка не может быть null");
        return this;
    }

    public BarrierLockBuilder locked() {
        return status(StatusLock.LOCKED);
    }

    public BarrierLock build() {
        BarrierLock lock = new BarrierLock(
                this.id,
                this.name,
                this.manufacturer,
                this.model,
                this.material,
                this.key);

        if (this.status == StatusLock.LOCKED) {
            lock.lock(this.key);
        }

        return lock;
    }
}
