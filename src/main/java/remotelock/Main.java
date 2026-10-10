package remotelock;

import remotelock.catalog.ArrayLockCatalog;
import remotelock.catalog.LockCatalog;
import remotelock.console.ConsoleMenu;
import remotelock.lock.LockFactory;
import remotelock.lock.type.barrier.BarrierLock;
import remotelock.lock.type.remotecontrol.RemoteControlLock;
import remotelock.lock.type.safe.SafeLock;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        LockFactory lockFactory = new LockFactory();

        RemoteControlLock entranceLock = lockFactory
                .remoteControl("Входная дверь")
                .manufacturer("Aqara")
                .model("Smart Lock U100")
                .material("Сталь")
                .build()
                .enableRemoteControl();

        BarrierLock parkingBarrier = lockFactory
                .barrier("Парковочный шлагбаум")
                .manufacturer("DoorHan")
                .model("Barrier Pro")
                .material("Алюминий")
                .build()
                .enableAutomaticMode();

        SafeLock safeLock = lockFactory
                .safe("Сейф", "1234")
                .manufacturer("Valberg")
                .model("ASM-30")
                .material("Сталь")
                .locked()
                .build();

        LockCatalog catalog = new ArrayLockCatalog()
                .add(entranceLock)
                .add(parkingBarrier)
                .add(safeLock);

        new ConsoleMenu(catalog, lockFactory).run();
    }
}
