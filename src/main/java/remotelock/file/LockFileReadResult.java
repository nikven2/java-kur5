package remotelock.file;

import java.util.Arrays;

import remotelock.lock.Lock;

public final class LockFileReadResult {
    private final Lock[] locks;
    private final int objectsFound;
    private final int propertiesRead;
    private final int propertiesNotFound;

    LockFileReadResult(
            Lock[] locks,
            int objectsFound,
            int propertiesRead,
            int propertiesNotFound) {
        this.locks = cloneLocks(locks);
        this.objectsFound = objectsFound;
        this.propertiesRead = propertiesRead;
        this.propertiesNotFound = propertiesNotFound;
    }

    public Lock[] locks() {
        return cloneLocks(this.locks);
    }

    public int objectsFound() {
        return this.objectsFound;
    }

    public int objectsRestored() {
        return this.locks.length;
    }

    public int propertiesRead() {
        return this.propertiesRead;
    }

    public int propertiesNotFound() {
        return this.propertiesNotFound;
    }

    private static Lock[] cloneLocks(Lock[] locks) {
        return Arrays.stream(locks)
                .map(Lock::clone)
                .toArray(Lock[]::new);
    }
}
