package remotelock.catalog;

import java.util.Arrays;
import java.util.Objects;

import remotelock.lock.Lock;
import remotelock.lock.StatusLock;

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
    public LockCatalog delete(int index) {
        this.checkIndex(index);

        for (int current = index; current < this.size - 1; current++) {
            this.locks[current] = this.locks[current + 1];
        }

        this.locks[this.size - 1] = null;
        this.size--;

        return this;
    }

    @Override
    public LockCatalog replace(int index, Lock lock) {
        this.checkIndex(index);
        Objects.requireNonNull(lock, "lock не может быть null");
        this.locks[index] = lock.clone();

        return this;
    }

    @Override
    public Lock get(int index) {
        this.checkIndex(index);
        return this.locks[index].clone();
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

    private void checkIndex(int index) {
        if (index < 0 || index >= this.size) {
            throw new IndexOutOfBoundsException(
                    "Нет замка с индексом " + index + ". Количество замков: " + this.size);
        }
    }

    private Lock[] copy(boolean resize) {
        Lock[] copy = Arrays.stream(this.locks)
                .map(lock -> lock == null ? null : lock.clone())
                .toArray(Lock[]::new);

        return Arrays.copyOf(copy, resize ? this.calculateNewLength(this.size) : this.size);
    }

    private int calculateNewLength(int currentLength) {
        return currentLength == 0 ? 1 : currentLength * 2;
    }
}
