package remotelock;

import remotelock.catalog.ArrayLockCatalog;
import remotelock.catalog.LockCatalog;
import remotelock.console.ConsoleMenu;
import remotelock.lock.RemoteControlLock;
import remotelock.lock.StatusLock;

public class Main {
    public static void main(String[] args) {
        RemoteControlLock defaultLock = new RemoteControlLock();
        RemoteControlLock entranceLock = new RemoteControlLock(
                "Входная дверь",
                StatusLock.LOCKED);
        RemoteControlLock garageLock = new RemoteControlLock.Builder()
                .lockName("Гараж")
                .status(StatusLock.UNLOCKED)
                .build();

        LockCatalog catalog = new ArrayLockCatalog()
                .add(defaultLock)
                .add(entranceLock)
                .add(garageLock);

        new ConsoleMenu(catalog).run();
    }
}
