package remotelock.catalog;

import remotelock.lock.Lock;
import remotelock.lock.StatusLock;

public interface LockCatalog {
    LockCatalog add(Lock lock);

    LockCatalog delete(int index);

    LockCatalog replace(int index, Lock lock);

    Lock[] getAll();

    Lock get(int index);

    int size();

    int countByStatus(StatusLock status);
}
