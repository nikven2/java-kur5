package remotelock;

import remotelock.catalog.ArrayLockCatalog;
import remotelock.catalog.LockCatalog;
import remotelock.console.ConsoleMenu;
import remotelock.lock.type.BarrierLock;
import remotelock.lock.type.RemoteControlLock;
import remotelock.lock.type.SafeLock;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        RemoteControlLock entranceLock = new RemoteControlLock(
                "Входная дверь",
                "Aqara",
                "Smart Lock U100",
                "Сталь",
                "RFID-A1",
                "RFID-A2")
                .enableRemoteControl();

        BarrierLock parkingBarrier = new BarrierLock(
                "Парковочный шлагбаум",
                "DoorHan",
                "Barrier Pro",
                "Алюминий",
                "SERVICE-KEY")
                .enableAutomaticMode();

        SafeLock safeLock = new SafeLock(
                "Сейф",
                "Valberg",
                "ASM-30",
                "Сталь",
                "1234",
                "SAFE-KEY");
        safeLock.lock();

        LockCatalog catalog = new ArrayLockCatalog()
                .add(entranceLock)
                .add(parkingBarrier)
                .add(safeLock);

        new ConsoleMenu(catalog).run();
    }
}
