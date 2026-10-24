package remotelock.catalog;

import java.util.Arrays;
import java.util.Objects;

import remotelock.lock.Lock;
import remotelock.lock.StatusLock;

public class ArrayLockCatalog implements LockCatalog {
    private int size;
    private Lock[] locks = new Lock[1];

    @Override
    public LockCatalog add(Lock lock) {
        Objects.requireNonNull(lock, "lock не может быть null");

        if (this.size == this.locks.length) {
            this.locks = Arrays.copyOf(
                    this.locks,
                    Math.max(1, this.locks.length * 2));
        }

        this.locks[this.size] = lock.clone();
        this.size++;
        return this;
    }

    @Override
    public LockCatalog delete(int index) {
        checkIndex(index);

        for (int current = index; current < this.size - 1; current++) {
            this.locks[current] = this.locks[current + 1];
        }

        this.locks[this.size - 1] = null;
        this.size--;
        return this;
    }

    @Override
    public LockCatalog replace(int index, Lock lock) {
        checkIndex(index);
        this.locks[index] = Objects.requireNonNull(
                lock,
                "lock не может быть null")
                .clone();
        return this;
    }

    @Override
    public LockCatalog replaceAll(Lock[] locks) {
        Objects.requireNonNull(locks, "locks не может быть null");

        this.locks = new Lock[Math.max(1, locks.length)];
        this.size = 0;

        for (Lock lock : locks) {
            add(lock);
        }

        return this;
    }

    @Override
    public Lock get(int index) {
        checkIndex(index);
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
                    "Нет замка с индексом "
                            + index
                            + ". Количество замков: "
                            + this.size);
        }
    }
}
