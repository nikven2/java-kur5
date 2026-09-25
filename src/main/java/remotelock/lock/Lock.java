package remotelock.lock;

public interface Lock {
    Lock lock();

    Lock unlock();

    StatusLock status();
}
