package remotelock.catalog;

import java.util.Arrays;
import java.util.Objects;

import remotelock.lock.Lock;
import remotelock.lock.StatusLock;

/**
 * ArrayLockCatalog
 */
public class ArrayLockCatalog implements LockCatalog {
    private int size = 0;
    private Lock[] locks = new Lock[this.calculateNewLength(0)];

    @Override
    public LockCatalog add(Lock lock) {
        Objects.requireNonNull(lock, "lock не может быть null");

        if (this.locks.length == this.size) {
            this.locks = this.copy(true);
        }

        this.locks[this.size] = lock.clone();

        this.size++;
        return this;
    }

    @Override
    public LockCatalog delete(int id) {
        this.checkId(id);
        if (id == size - 1) {
            this.locks[id] = null;
            this.size--;
            return this;
        }

        for (int index = id; index < this.size - 1; index++) {
            this.locks[index] = this.locks[index + 1];
        }

        this.locks[this.size - 1] = null;
        this.size--;

        return this;
    }

    @Override
    public LockCatalog replace(int id, Lock lock) {
        this.checkId(id);
        Objects.requireNonNull(lock, "lock не может быть null");
        this.locks[id] = lock.clone();

        return this;
    }

    @Override
    public Lock getById(int id) {
        this.checkId(id);
        return this.locks[id].clone();
    }

    @Override
    public Lock[] getAll() {
        return Arrays.stream(this.locks)
                .limit(this.size)
                .map(Lock::clone)
                .toArray(Lock[]::new);
    }

    @Override
    public int size() {
        return this.size;
    }

    @Override
    public int countByStatus(StatusLock status) {
        Objects.requireNonNull(status, "status не может быть null");

        return (int) Arrays.stream(this.locks)
                .limit(this.size)
                .filter(lock -> lock.status() == status)
                .count();
    }

    private void checkId(int id) {
        if (id < 0 || id >= this.size) {
            throw new IndexOutOfBoundsException(
                    "Нет замка с индексом " + id + ". Количество замков: " + this.size);
        }

    }

    private Lock[] copy(boolean resize) {
        Lock[] copy = Arrays.stream(this.locks).map(lock -> lock == null ? null : lock.clone())
                .toArray(Lock[]::new);
        return Arrays.copyOf(copy, resize ? this.calculateNewLength(size) : size);

    }

    private int calculateNewLength(int currentLength) {
        return currentLength == 0 ? 1 : currentLength * 2;
    }

}
