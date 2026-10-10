package remotelock.lock;

import java.util.Objects;
import java.util.UUID;

import remotelock.lock.key.KeyFactory;
import remotelock.lock.type.barrier.BarrierLockBuilder;
import remotelock.lock.type.barrier.BarrierLockFactory;
import remotelock.lock.type.remotecontrol.RemoteControlLockBuilder;
import remotelock.lock.type.remotecontrol.RemoteControlLockFactory;
import remotelock.lock.type.safe.SafeLockBuilder;
import remotelock.lock.type.safe.SafeLockFactory;

public final class LockFactory {
    private final RemoteControlLockFactory remoteControlLockFactory;
    private final BarrierLockFactory barrierLockFactory;
    private final SafeLockFactory safeLockFactory;

    public LockFactory() {
        this(new KeyFactory());
    }

    public LockFactory(KeyFactory keyFactory) {
        Objects.requireNonNull(keyFactory, "Фабрика ключей не может быть null");

        this.remoteControlLockFactory = new RemoteControlLockFactory(keyFactory);
        this.barrierLockFactory = new BarrierLockFactory(keyFactory);
        this.safeLockFactory = new SafeLockFactory(keyFactory);
    }

    public RemoteControlLockBuilder remoteControl(String name) {
        return this.remoteControlLockFactory.builder(name);
    }

    public BarrierLockBuilder barrier(String name) {
        return this.barrierLockFactory.builder(name);
    }

    public SafeLockBuilder safe(String name, String accessCode) {
        return this.safeLockFactory.builder(name, accessCode);
    }

    public RemoteControlLockBuilder restoreRemoteControl(
            String name,
            String keyName,
            UUID keyId) {
        return this.remoteControlLockFactory.restoreBuilder(name, keyName, keyId);
    }

    public BarrierLockBuilder restoreBarrier(
            String name,
            String keyName,
            UUID keyId) {
        return this.barrierLockFactory.restoreBuilder(name, keyName, keyId);
    }

    public SafeLockBuilder restoreSafe(
            String name,
            String accessCode,
            String keyName,
            UUID keyId) {
        return this.safeLockFactory.restoreBuilder(name, accessCode, keyName, keyId);
    }
}
