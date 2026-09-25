package remotelock.lock;

import remotelock.logger.Logger;
import remotelock.logger.MyLogger;

/**
 * RemoteControlLock
 * default status: {@link StatusLock}.Locking
 * default logger: {@link MyLogger}
 */
public class RemoteControlLock implements Lock {
    private static int countIntilization = 0;
    private final Logger logger;

    private String lockName;
    private StatusLock status;

    public RemoteControlLock(RemoteControlLock lock) {
        this.lockName = lock.lockName;
        this.logger = lock.logger;
        this.status = lock.status;
    }

    private RemoteControlLock(Builder builder) {
        this.lockName = builder.lockName;
        this.logger = builder.logger;
        this.status = builder.status;

        countIntilization++;
    }

    @Override
    public Lock clone() {
        return new RemoteControlLock(this);
    }

    @Override
    public RemoteControlLock lock() {
        if (this.status == StatusLock.UNLOCKING) {
            this.status = StatusLock.LOCKING;
            this.logger.info("[" + this.lockName + "] Замок заблокирован.");
        } else {
            this.logger.info("[" + this.lockName + "] Команда блокировки проигнорирована: замок уже заблокирован.");
        }

        return this;
    }

    @Override
    public Lock unlock() {
        if (this.status == StatusLock.LOCKING) {
            this.status = StatusLock.UNLOCKING;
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

    public static class Builder {
        private String lockName;
        private Logger logger;
        private StatusLock status;

        public Builder() {
            this.lockName = "lock-" + countIntilization;
            this.status = StatusLock.LOCKING;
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
