package remotelock.server;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import remotelock.catalog.ArrayLockCatalog;
import remotelock.controller.LockController;
import remotelock.lock.Lock;
import remotelock.lock.LockFactory;
import remotelock.lock.key.Key;
import remotelock.lock.type.barrier.BarrierLock;
import remotelock.lock.type.remotecontrol.RemoteControlLock;
import remotelock.lock.type.safe.SafeLock;
import remotelock.protocol.*;

public final class LockService {
    private final LockController controller;

    public LockService(Path file) throws IOException {
        controller = new LockController(new ArrayLockCatalog(), new LockFactory(), file);
        controller.readInputFile();
    }

    public synchronized Response handle(Request request) {
        try {
            return switch (request.command()) {
                case LIST -> {
                    requireArguments(request, 0);
                    yield Response.ok("", states());
                }
                case GET -> {
                    requireArguments(request, 0);
                    yield Response.ok("", List.of(state(controller.get(indexOf(request.lockId())))));
                }
                default -> perform(request);
            };
        } catch (IllegalArgumentException | IllegalStateException | IOException e) {
            return Response.error(e.getMessage() == null ? "Ошибка операции" : e.getMessage());
        }
    }

    public synchronized List<LockState> states() {
        return Arrays.stream(controller.getAll()).map(LockService::state).toList();
    }

    private Response perform(Request request) throws IOException {
        int index = indexOf(request.lockId());
        Lock lock = controller.get(index);
        String failure = null;
        try {
            switch (request.command()) {
                case LOCK -> {
                    requireArguments(request, 1);
                    lock.lock(key(request.arguments().getFirst()));
                }
                case UNLOCK -> {
                    requireArguments(request, lock instanceof SafeLock ? 2 : 1);
                    Key key = key(request.arguments().getFirst());
                    if (lock instanceof SafeLock safe) {
                        safe.unlock(key, request.arguments().get(1));
                    } else {
                        lock.unlock(key);
                    }
                }
                case REMOTE_LOCK -> {
                    requireArguments(request, 0);
                    remote(lock).remoteLock();
                }
                case REMOTE_UNLOCK -> {
                    requireArguments(request, 0);
                    remote(lock).remoteUnlock();
                }
                case RAISE_BARRIER -> {
                    requireArguments(request, 1);
                    barrier(lock).raiseBarrier(key(request.arguments().getFirst()));
                }
                case LOWER_BARRIER -> {
                    requireArguments(request, 1);
                    barrier(lock).lowerBarrier(key(request.arguments().getFirst()));
                }
                case PROCESS_VEHICLE -> {
                    requireArguments(request, 0);
                    barrier(lock).processVehicle();
                }
                case RESET_BLOCKING -> {
                    requireArguments(request, 1);
                    safe(lock).resetBlocking(request.arguments().getFirst());
                }
                default -> throw new IllegalArgumentException("Неизвестная операция");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            failure = e.getMessage();
        }

        // Failed operations can also change the model (e.g. failed safe attempts).
        controller.update(index, lock);
        controller.saveChanges();
        return new Response(failure == null, failure == null ? "Операция выполнена" : failure,
                List.of(state(lock)));
    }

    private int indexOf(UUID id) {
        Lock[] locks = controller.getAll();
        for (int i = 0; i < locks.length; i++) {
            if (locks[i].id().equals(id)) {
                return i;
            }
        }
        throw new IllegalArgumentException("Устройство не найдено: " + id);
    }

    private Key key(String value) {
        UUID id = UUID.fromString(value);
        return Arrays.stream(controller.getAll())
                .map(Lock::key)
                .filter(key -> key.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Ключ не найден: " + id));
    }

    private static RemoteControlLock remote(Lock lock) {
        if (lock instanceof RemoteControlLock remote) return remote;
        throw new IllegalArgumentException("Операция не поддерживается этим типом");
    }

    private static BarrierLock barrier(Lock lock) {
        if (lock instanceof BarrierLock barrier) return barrier;
        throw new IllegalArgumentException("Операция не поддерживается этим типом");
    }

    private static SafeLock safe(Lock lock) {
        if (lock instanceof SafeLock safe) return safe;
        throw new IllegalArgumentException("Операция не поддерживается этим типом");
    }

    private static void requireArguments(Request request, int count) {
        if (request.arguments().size() != count) {
            throw new IllegalArgumentException("Некорректное количество аргументов");
        }
    }

    private static LockState state(Lock lock) {
        LockState.Details details = switch (lock) {
            case RemoteControlLock r -> new LockState.Remote(r.remoteControlEnabled(), r.autoLockEnabled(),
                    r.batteryLevel(), r.signalLevel(), r.remoteOperationsCount());
            case BarrierLock b -> new LockState.Barrier(b.automaticModeEnabled(), b.vehicleDetected(),
                    b.obstacleDetected(), b.motorTemperature(), b.passageCount());
            case SafeLock s -> new LockState.Safe(s.alarmEnabled(), s.blocked(), s.failedAttempts(),
                    s.vibrationLevel());
            default -> throw new IllegalArgumentException("Неизвестный тип замка");
        };
        return new LockState(lock.id(), lock.name(), lock.manufacturer(), lock.model(), lock.material(),
                lock.key().id(), lock.key().name(), lock.status(), details);
    }
}
