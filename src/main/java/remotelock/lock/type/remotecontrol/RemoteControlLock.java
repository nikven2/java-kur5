package remotelock.lock.type.remotecontrol;

import java.util.concurrent.ThreadLocalRandom;

import remotelock.lock.key.Key;
import remotelock.lock.Lock;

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

    RemoteControlLock(String lockName, Key key) {
        super(lockName, key);

        this.remoteControlEnabled = false;
        this.autoLockEnabled = false;
        this.batteryLevel = MAX_BATTERY_LEVEL;
        this.signalLevel = MAX_SIGNAL_LEVEL;
        this.remoteOperationsCount = 0;
    }

    RemoteControlLock(
            String lockName,
            String manufacturer,
            String model,
            String material,
            Key key) {
        super(lockName, manufacturer, model, material, key);

        this.remoteControlEnabled = false;
        this.autoLockEnabled = false;
        this.batteryLevel = MAX_BATTERY_LEVEL;
        this.signalLevel = MAX_SIGNAL_LEVEL;
        this.remoteOperationsCount = 0;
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

    @Override
    public RemoteControlLock clone() {
        return new RemoteControlLock(this);
    }

    private void prepareRemoteOperation() {
        if (!this.remoteControlEnabled) {
            throw new IllegalStateException(
                    "Удаленное управление отключено");
        }

        randomizeBatteryLevel();
        randomizeSignalLevel();
        requireRemoteOperationAvailable();
    }

    private void randomizeBatteryLevel() {
        this.batteryLevel = ThreadLocalRandom.current()
                .nextInt(MIN_BATTERY_LEVEL, MAX_BATTERY_LEVEL + 1);
    }

    private void randomizeSignalLevel() {
        this.signalLevel = ThreadLocalRandom.current()
                .nextInt(MIN_SIGNAL_LEVEL, MAX_SIGNAL_LEVEL + 1);
    }

    private void requireRemoteOperationAvailable() {
        if (this.batteryLevel == 0) {
            throw new IllegalStateException(
                    "Батарея замка разряжена");
        }

        if (this.signalLevel == 0) {
            throw new IllegalStateException(
                    "Отсутствует сигнал удаленного управления");
        }
    }
}
