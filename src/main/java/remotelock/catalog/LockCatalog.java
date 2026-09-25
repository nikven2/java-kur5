package remotelock.catalog;

import remotelock.lock.Lock;
import remotelock.lock.StatusLock;

/**
 * LockCatalog
 */
public interface LockCatalog {
    LockCatalog add(Lock lock);

    LockCatalog delete(int id);

    LockCatalog replace(int id, Lock lock);

    Lock[] getAll();

    Lock getById(int id);

    int size();

    int countByStatus(StatusLock status);
}
