package remotelock.lock.type;

import remotelock.lock.Lock;
import java.util.concurrent.ThreadLocalRandom;

public final class BarrierLock extends Lock {
    private static final int MIN_MOTOR_TEMPERATURE = 20;
    private static final int MAX_MOTOR_TEMPERATURE = 100;

    private boolean automaticModeEnabled;
    private boolean vehicleDetected;
    private boolean obstacleDetected;
    private int motorTemperature;
    private int passageCount;

    public BarrierLock(String lockName) {
        super(lockName);

        this.automaticModeEnabled = false;
        this.vehicleDetected = false;
        this.obstacleDetected = false;
        this.motorTemperature = MIN_MOTOR_TEMPERATURE;
        this.passageCount = 0;
    }

    public BarrierLock(
            String lockName,
            String manufacturer,
            String model,
            String material,
            String... keys) {
        super(lockName, manufacturer, model, material, keys);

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

    @Override
    public BarrierLock lock() {
        lockInternal();
        return this;
    }

    @Override
    public BarrierLock unlock() {
        unlockInternal();
        return this;
    }

    public BarrierLock raiseBarrier() {
        prepareOperation();

        if (this.obstacleDetected) {
            throw new IllegalStateException(
                    "Шлагбаум невозможно поднять: обнаружено препятствие");
        }

        unlockInternal();
        return this;
    }

    public BarrierLock lowerBarrier() {
        prepareOperation();

        if (this.obstacleDetected) {
            throw new IllegalStateException(
                    "Шлагбаум невозможно опустить: обнаружено препятствие");
        }

        lockInternal();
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

        raiseBarrier();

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
