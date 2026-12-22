package remotelock.lock.type.barrier;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import remotelock.lock.Lock;
import remotelock.lock.key.Key;

public final class BarrierLock extends Lock {
    private static final int MIN_MOTOR_TEMPERATURE = 20;
    private static final int MAX_MOTOR_TEMPERATURE = 100;

    private boolean automaticModeEnabled;
    private boolean vehicleDetected;
    private boolean obstacleDetected;
    private int motorTemperature = MIN_MOTOR_TEMPERATURE;
    private int passageCount;

    BarrierLock(
            UUID id,
            String lockName,
            String manufacturer,
            String model,
            String material,
            Key key) {
        super(id, lockName, manufacturer, model, material, key);
    }

    private BarrierLock(BarrierLock lock) {
        super(lock);
        this.automaticModeEnabled = lock.automaticModeEnabled;
        this.vehicleDetected = lock.vehicleDetected;
        this.obstacleDetected = lock.obstacleDetected;
        this.motorTemperature = lock.motorTemperature;
        this.passageCount = lock.passageCount;
    }

    public BarrierLock enableAutomaticMode() {
        this.automaticModeEnabled = true;
        return this;
    }

    public BarrierLock disableAutomaticMode() {
        this.automaticModeEnabled = false;
        return this;
    }

    public BarrierLock raiseBarrier(Key key) {
        requireValidKey(key);
        prepareOperation();
        raiseBarrierInternal();
        return this;
    }

    public BarrierLock lowerBarrier(Key key) {
        requireValidKey(key);
        prepareOperation();
        lowerBarrierInternal();
        return this;
    }

    public BarrierLock processVehicle() {
        if (!this.automaticModeEnabled) {
            throw new IllegalStateException(
                    "Автоматический режим отключен");
        }

        this.vehicleDetected = ThreadLocalRandom.current().nextBoolean();
        if (!this.vehicleDetected) {
            return this;
        }

        prepareOperation();
        raiseBarrierInternal();
        this.passageCount++;
        return this;
    }

    public boolean automaticModeEnabled() {
        return this.automaticModeEnabled;
    }

    public boolean vehicleDetected() {
        return this.vehicleDetected;
    }

    public boolean obstacleDetected() {
        return this.obstacleDetected;
    }

    public int motorTemperature() {
        return this.motorTemperature;
    }

    public int passageCount() {
        return this.passageCount;
    }

    public void refreshTelemetry() {
        this.vehicleDetected = ThreadLocalRandom.current().nextBoolean();
        this.obstacleDetected = ThreadLocalRandom.current().nextBoolean();
        this.motorTemperature = ThreadLocalRandom.current()
                .nextInt(MIN_MOTOR_TEMPERATURE, MAX_MOTOR_TEMPERATURE + 1);
    }

    @Override
    public BarrierLock clone() {
        return new BarrierLock(this);
    }

    private void raiseBarrierInternal() {
        requireNoObstacle("поднять");
        unlockInternal();
    }

    private void lowerBarrierInternal() {
        requireNoObstacle("опустить");
        lockInternal();
    }

    private void prepareOperation() {
        this.motorTemperature = ThreadLocalRandom.current()
                .nextInt(
                        MIN_MOTOR_TEMPERATURE,
                        MAX_MOTOR_TEMPERATURE + 1);
        this.obstacleDetected = ThreadLocalRandom.current().nextBoolean();

        if (this.motorTemperature >= MAX_MOTOR_TEMPERATURE) {
            throw new IllegalStateException(
                    "Двигатель шлагбаума перегрет");
        }
    }

    private void requireNoObstacle(String operation) {
        if (this.obstacleDetected) {
            throw new IllegalStateException(
                    "Шлагбаум невозможно "
                            + operation
                            + ": обнаружено препятствие");
        }
    }
}
