package remotelock.lock.type;

import java.util.concurrent.ThreadLocalRandom;

import remotelock.lock.Lock;

public final class SafeLock extends Lock {
    private static final int MIN_VIBRATION_LEVEL = 0;
    private static final int MAX_VIBRATION_LEVEL = 100;

    private static final int DEFAULT_MAX_ATTEMPTS = 3;

    private String accessCode;

    private boolean alarmEnabled;
    private boolean blocked;

    private int failedAttempts;
    private int vibrationLevel;

    public SafeLock(String lockName, String accessCode) {
        super(lockName);

        this.accessCode = requireAccessCode(accessCode);
        this.alarmEnabled = true;
        this.blocked = false;
        this.failedAttempts = 0;
        this.vibrationLevel = MIN_VIBRATION_LEVEL;
    }

    public SafeLock(
            String lockName,
            String manufacturer,
            String model,
            String material,
            String accessCode,
            String... keys) {
        super(lockName, manufacturer, model, material, keys);

        this.accessCode = requireAccessCode(accessCode);
        this.alarmEnabled = true;
        this.blocked = false;
        this.failedAttempts = 0;
        this.vibrationLevel = MIN_VIBRATION_LEVEL;
    }

    private SafeLock(SafeLock lock) {
        super(lock);

        this.accessCode = lock.accessCode;
        this.alarmEnabled = lock.alarmEnabled;
        this.blocked = lock.blocked;
        this.failedAttempts = lock.failedAttempts;
        this.vibrationLevel = lock.vibrationLevel;
    }

    @Override
    public SafeLock lock() {
        lockInternal();
        return this;
    }

    @Override
    public SafeLock unlock() {
        throw new IllegalStateException("Для разблокировки сейфа требуется код доступа");
    }

    public SafeLock unlock(String accessCode) {
        prepareUnlockAttempt();

        if (!this.accessCode.equals(accessCode)) {
            registerFailedAttempt();

            throw new IllegalArgumentException(
                    "Неверный код сейфа");
        }

        this.failedAttempts = 0;
        unlockInternal();

        return this;
    }

    public SafeLock changeAccessCode(String oldAccessCode, String newAccessCode) {
        if (!this.accessCode.equals(oldAccessCode)) {
            throw new IllegalArgumentException(
                    "Неверный текущий код сейфа");
        }

        this.accessCode = requireAccessCode(newAccessCode);

        return this;
    }

    public SafeLock enableAlarm() {
        this.alarmEnabled = true;
        return this;
    }

    public SafeLock disableAlarm() {
        this.alarmEnabled = false;
        return this;
    }

    public SafeLock resetBlocking(String accessCode) {
        if (!this.accessCode.equals(accessCode)) {
            throw new IllegalArgumentException(
                    "Неверный код сейфа");
        }

        this.blocked = false;
        this.failedAttempts = 0;

        return this;
    }

    public boolean alarmEnabled() {
        return this.alarmEnabled;
    }

    public boolean blocked() {
        return this.blocked;
    }

    public int failedAttempts() {
        return this.failedAttempts;
    }

    public int vibrationLevel() {
        return this.vibrationLevel;
    }

    @Override
    public SafeLock clone() {
        return new SafeLock(this);
    }

    private void prepareUnlockAttempt() {
        if (this.blocked) {
            throw new IllegalStateException(
                    "Сейф заблокирован");
        }

        randomizeVibrationLevel();

        if (this.alarmEnabled && this.vibrationLevel == MAX_VIBRATION_LEVEL) {
            throw new IllegalStateException(
                    "Сработала сигнализация сейфа");
        }
    }

    private void registerFailedAttempt() {
        this.failedAttempts++;

        if (this.failedAttempts >= DEFAULT_MAX_ATTEMPTS) {
            this.blocked = true;
        }
    }

    private void randomizeVibrationLevel() {
        this.vibrationLevel = ThreadLocalRandom.current()
                .nextInt(
                        MIN_VIBRATION_LEVEL,
                        MAX_VIBRATION_LEVEL + 1);
    }

    private static String requireAccessCode(String accessCode) {
        if (accessCode == null || accessCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Код сейфа не может быть пустым");
        }

        return accessCode.trim();
    }
}
