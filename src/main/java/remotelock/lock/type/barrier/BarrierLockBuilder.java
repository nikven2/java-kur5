package remotelock.lock.type.barrier;

import java.util.Objects;

import remotelock.lock.StatusLock;
import remotelock.lock.key.Key;

public final class BarrierLockBuilder {
    private static final String DEFAULT_PROPERTY_VALUE = "Не указано";

    private final String name;
    private final Key key;

    private String manufacturer = DEFAULT_PROPERTY_VALUE;
    private String model = DEFAULT_PROPERTY_VALUE;
    private String material = DEFAULT_PROPERTY_VALUE;
    private StatusLock status = StatusLock.UNLOCKED;

    BarrierLockBuilder(String name, Key key) {
        this.name = name;
        this.key = key;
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
        this.status = Objects.requireNonNull(status, "Состояние замка не может быть null");
        return this;
    }

    public BarrierLockBuilder locked() {
        return this.status(StatusLock.LOCKED);
    }

    public BarrierLock build() {
        BarrierLock lock = new BarrierLock(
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
