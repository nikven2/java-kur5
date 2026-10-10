package remotelock.lock.type.barrier;

import java.util.concurrent.ThreadLocalRandom;

import remotelock.lock.key.Key;
import remotelock.lock.Lock;

public final class BarrierLock extends Lock {
    private static final int MIN_MOTOR_TEMPERATURE = 20;
    private static final int MAX_MOTOR_TEMPERATURE = 100;

    private boolean automaticModeEnabled;
    private boolean vehicleDetected;
    private boolean obstacleDetected;
    private int motorTemperature;
    private int passageCount;

    BarrierLock(String lockName, Key key) {
        super(lockName, key);

        this.automaticModeEnabled = false;
        this.vehicleDetected = false;
        this.obstacleDetected = false;
        this.motorTemperature = MIN_MOTOR_TEMPERATURE;
        this.passageCount = 0;
    }

    BarrierLock(
            String lockName,
            String manufacturer,
            String model,
            String material,
            Key key) {
        super(lockName, manufacturer, model, material, key);

        this.automaticModeEnabled = false;
        this.vehicleDetected = false;
        this.obstacleDetected = false;
        this.motorTemperature = MIN_MOTOR_TEMPERATURE;
        this.passageCount = 0;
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

        randomizeVehicleDetection();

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

    @Override
    public BarrierLock clone() {
        return new BarrierLock(this);
    }

    private void raiseBarrierInternal() {
        if (this.obstacleDetected) {
            throw new IllegalStateException(
                    "Шлагбаум невозможно поднять: обнаружено препятствие");
        }
        unlockInternal();
    }

    private void lowerBarrierInternal() {
        if (this.obstacleDetected) {
            throw new IllegalStateException(
                    "Шлагбаум невозможно опустить: обнаружено препятствие");
        }
        lockInternal();
    }

    private void prepareOperation() {
        randomizeMotorTemperature();
        randomizeObstacleDetection();

        if (this.motorTemperature >= MAX_MOTOR_TEMPERATURE) {
            throw new IllegalStateException(
                    "Двигатель шлагбаума перегрет");
        }
    }

    private void randomizeMotorTemperature() {
        this.motorTemperature = ThreadLocalRandom.current()
                .nextInt(
                        MIN_MOTOR_TEMPERATURE,
                        MAX_MOTOR_TEMPERATURE + 1);
    }

    private void randomizeVehicleDetection() {
        this.vehicleDetected = ThreadLocalRandom.current()
                .nextBoolean();
    }

    private void randomizeObstacleDetection() {
        this.obstacleDetected = ThreadLocalRandom.current()
                .nextBoolean();
    }
}
