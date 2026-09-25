package remotelock.lock;

import java.util.Objects;

import remotelock.logger.Logger;
import remotelock.logger.MyLogger;

/**
 * RemoteControlLock
 * default status: {@link StatusLock#LOCKED}
 * default logger: {@link MyLogger}
 */
public class RemoteControlLock implements Lock {
    private static int initializationCount = 0;
    private final Logger logger;

    private String lockName;
    private StatusLock status;

    public RemoteControlLock() {
        this(new Builder());
    }

    public RemoteControlLock(String lockName, StatusLock status) {
        this(new Builder()
                .lockName(lockName)
                .status(status));
    }

    public RemoteControlLock(RemoteControlLock lock) {
        this.lockName = lock.lockName;
        this.logger = lock.logger;
        this.status = lock.status;
    }

    private RemoteControlLock(Builder builder) {
        this.lockName = requireName(builder.lockName);
        this.logger = Objects.requireNonNull(builder.logger, "logger не может быть null");
        this.status = Objects.requireNonNull(builder.status, "status не может быть null");

        initializationCount++;
    }

    @Override
    public Lock clone() {
        return new RemoteControlLock(this);
    }

    @Override
    public RemoteControlLock lock() {
        if (this.status == StatusLock.UNLOCKED) {
            this.status = StatusLock.LOCKED;
            this.logger.info("[" + this.lockName + "] Замок заблокирован.");
        } else {
            this.logger.info("[" + this.lockName + "] Команда блокировки проигнорирована: замок уже заблокирован.");
        }

        return this;
    }

    @Override
    public Lock unlock() {
        if (this.status == StatusLock.LOCKED) {
            this.status = StatusLock.UNLOCKED;
            this.logger.info("[" + this.lockName + "] Замок разблокирован.");
        } else {
            this.logger.info("[" + this.lockName + "] Команда разблокировки проигнорирована: замок уже разблокирован.");
        }

        return this;
    }

    @Override
    public StatusLock status() {
        this.logger.info("[" + this.lockName + "] Запрошено состояние замка: " + this.status + ".");
        return this.status;
    }

    @Override
    public String name() {
        return this.lockName;
    }

    @Override
    public Lock rename(String name) {
        this.lockName = requireName(name);
        return this;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя замка не может быть пустым");
        }

        return name;
    }

    public static class Builder {
        private String lockName;
        private Logger logger;
        private StatusLock status;

        public Builder() {
            this.lockName = "lock-" + initializationCount;
            this.status = StatusLock.LOCKED;
            this.logger = new MyLogger();
        }

        public Builder status(StatusLock status) {
            this.status = status;
            return this;
        }

        public Builder logger(Logger logger) {
            this.logger = logger;
            return this;
        }

        public Builder lockName(String lockName) {
            this.lockName = lockName;
            return this;
        }

        public RemoteControlLock build() {
            return new RemoteControlLock(this);
        }
    }
}
