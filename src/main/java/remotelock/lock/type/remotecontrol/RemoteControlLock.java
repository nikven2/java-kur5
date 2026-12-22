package remotelock.lock.type.remotecontrol;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import remotelock.lock.Lock;
import remotelock.lock.key.Key;

public final class RemoteControlLock extends Lock {
    private static final int MIN_BATTERY_LEVEL = 0;
    private static final int MAX_BATTERY_LEVEL = 100;
    private static final int MIN_SIGNAL_LEVEL = 0;
    private static final int MAX_SIGNAL_LEVEL = 100;

    private boolean remoteControlEnabled;
    private boolean autoLockEnabled;
    private int batteryLevel;
    private int signalLevel;
    private int remoteOperationsCount;

    RemoteControlLock(
            UUID id,
            String lockName,
            String manufacturer,
            String model,
            String material,
            Key key) {
        super(id, lockName, manufacturer, model, material, key);
        this.batteryLevel = MAX_BATTERY_LEVEL;
        this.signalLevel = MAX_SIGNAL_LEVEL;
    }

    private RemoteControlLock(RemoteControlLock lock) {
        super(lock);
        this.remoteControlEnabled = lock.remoteControlEnabled;
        this.autoLockEnabled = lock.autoLockEnabled;
        this.batteryLevel = lock.batteryLevel;
        this.signalLevel = lock.signalLevel;
        this.remoteOperationsCount = lock.remoteOperationsCount;
    }

    public RemoteControlLock enableRemoteControl() {
        this.remoteControlEnabled = true;
        return this;
    }

    public RemoteControlLock disableRemoteControl() {
        this.remoteControlEnabled = false;
        return this;
    }

    public RemoteControlLock enableAutoLock() {
        this.autoLockEnabled = true;
        return this;
    }

    public RemoteControlLock disableAutoLock() {
        this.autoLockEnabled = false;
        return this;
    }

    public RemoteControlLock remoteLock() {
        prepareRemoteOperation();
        lockInternal();
        this.remoteOperationsCount++;
        return this;
    }

    public RemoteControlLock remoteUnlock() {
        prepareRemoteOperation();
        unlockInternal();
        this.remoteOperationsCount++;
        return this;
    }

    public boolean canUseRemoteControl() {
        return this.remoteControlEnabled
                && this.batteryLevel > 0
                && this.signalLevel > 0;
    }

    public boolean remoteControlEnabled() {
        return this.remoteControlEnabled;
    }

    public boolean autoLockEnabled() {
        return this.autoLockEnabled;
    }

    public int batteryLevel() {
        return this.batteryLevel;
    }

    public int signalLevel() {
        return this.signalLevel;
    }

    public int remoteOperationsCount() {
        return this.remoteOperationsCount;
    }

    public void refreshTelemetry() {
        this.batteryLevel = ThreadLocalRandom.current()
                .nextInt(MIN_BATTERY_LEVEL, MAX_BATTERY_LEVEL + 1);
        this.signalLevel = ThreadLocalRandom.current()
                .nextInt(MIN_SIGNAL_LEVEL, MAX_SIGNAL_LEVEL + 1);
    }

    @Override
    public RemoteControlLock clone() {
        return new RemoteControlLock(this);
    }

    private void prepareRemoteOperation() {
        if (!this.remoteControlEnabled) {
            throw new IllegalStateException(
                    "Удаленное управление отключено");
        }

        refreshTelemetry();

        if (this.batteryLevel == 0) {
            throw new IllegalStateException("Батарея замка разряжена");
        }

        if (this.signalLevel == 0) {
            throw new IllegalStateException(
                    "Отсутствует сигнал удаленного управления");
        }
    }
}
