package remotelock.lock;

public interface Lock {
    Lock clone();

    Lock lock();

    Lock unlock();

    StatusLock status();

    String name();

    Lock rename(String name);
}
