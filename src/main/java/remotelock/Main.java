package remotelock;

import java.nio.file.Path;

import remotelock.catalog.ArrayLockCatalog;
import remotelock.catalog.LockCatalog;
import remotelock.console.ConsoleMenu;
import remotelock.controller.LockController;
import remotelock.lock.LockFactory;
import remotelock.lock.type.barrier.BarrierLock;
import remotelock.lock.type.remotecontrol.RemoteControlLock;
import remotelock.lock.type.safe.SafeLock;

public final class Main {
    private static final String DEFAULT_INPUT_FILE = "src/locks.txt";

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

        Path inputFile = Path.of(args.length > 0 ? args[0] : DEFAULT_INPUT_FILE);
        LockController controller = new LockController(catalog, lockFactory, inputFile);

        new ConsoleMenu(controller).run();
    }
}
