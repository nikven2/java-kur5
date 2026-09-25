package remotelock.catalog;

import remotelock.lock.Lock;

/**
 * LockCatalog
 */
public interface LockCatalog {
    LockCatalog add(Lock lock);

    LockCatalog delete(int id);

    LockCatalog replace(int id, Lock lock);

    Lock[] getAll();

    Lock getById(int id);
}
