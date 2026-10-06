package remotelock.lock;

public abstract class Lock {
    private static int countInitLock = 0;

    protected int id;
    protected String lockName;
    protected StatusLock status;

    protected Lock(String name) {
        this.id = getNewId();
        this.status = StatusLock.UNLOCKED;
        this.lockName = requireName(name);
    }

    protected Lock(Lock lock) {
        this.id = lock.id;
        this.status = lock.status;
        this.lockName = lock.lockName;
    }

    public final String name() {
        return this.lockName;
    }

    public final StatusLock status() {
        return this.status;
    }

    public final Lock rename(String name) {
        this.lockName = requireName(name);
        return this;
    }

    public Lock lock() {
        if (this.status == StatusLock.UNLOCKED) {
            this.status = StatusLock.LOCKED;
        }

        return this;
    }

    public Lock unlock() {
        if (this.status == StatusLock.LOCKED) {
            this.status = StatusLock.UNLOCKED;
        }

        return this;
    }

    public abstract Lock clone();

    protected static int getNewId() {
        return countInitLock++;
    }

    protected static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Имя замка не может быть пустым");
        }

        return name;
    }
}
