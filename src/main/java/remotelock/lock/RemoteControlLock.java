package remotelock.lock;

import remotelock.logger.Logger;
import remotelock.logger.MyLogger;

/**
 * RemoteControlLock
 * default status: {@link StatusLock}.Locking
 * default logger: {@link MyLogger}
 */
public class RemoteControlLock implements Lock {
    private final Logger logger;

    private StatusLock status;

    private RemoteControlLock(Builder builder) {
        this.logger = builder.logger;
        this.status = builder.status;
    }

    @Override
    public RemoteControlLock lock() {
        if (this.status == StatusLock.UNLOCKING) {
            this.status = StatusLock.LOCKING;
            this.logger.info("Замок заблокирован.");
        } else {
            this.logger.info("Команда блокировки проигнорирована: замок уже заблокирован.");
        }

        return this;
    }

    @Override
    public Lock unlock() {
        if (this.status == StatusLock.LOCKING) {
            this.status = StatusLock.UNLOCKING;
            this.logger.info("Замок разблокирован.");
        } else {
            this.logger.info("Команда разблокировки проигнорирована: замок уже разблокирован.");
        }

        return this;
    }

    @Override
    public StatusLock status() {
        this.logger.info("Запрошено состояние замка: " + this.status + ".");
        return this.status;
    }

    public static class Builder {
        private Logger logger;
        private StatusLock status;

        public Builder() {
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

        public RemoteControlLock build() {
            return new RemoteControlLock(this);
        }
    }
}
