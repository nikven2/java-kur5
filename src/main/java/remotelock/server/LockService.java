package remotelock.server;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import remotelock.catalog.ArrayLockCatalog;
import remotelock.controller.LockController;
import remotelock.controller.FileMonitoringController;
import remotelock.file.LockFileReadResult;
import remotelock.lock.StatusLock;
import remotelock.lock.Lock;
import remotelock.lock.LockFactory;
import remotelock.lock.key.Key;
import remotelock.lock.type.barrier.BarrierLock;
import remotelock.lock.type.remotecontrol.RemoteControlLock;
import remotelock.lock.type.safe.SafeLock;
import remotelock.protocol.*;

public final class LockService {
    private final LockController controller;
    private final FileMonitoringController files = new FileMonitoringController(new LockFactory());
    private final Path storageDirectory;
    private final Map<UUID, CsvSession> csvSessions = new HashMap<>();

    private record CsvSession(Path path, Lock[] previous, Instant lastSample) {
    }

    public LockService(Path file) throws IOException {
        Path absolute = file.toAbsolutePath().normalize();
        storageDirectory = absolute.getParent().toRealPath();
        controller = new LockController(new ArrayLockCatalog(), new LockFactory(),
                storageDirectory.resolve(absolute.getFileName()));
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
                case ADD -> add(request);
                case DELETE -> {
                    requireArguments(request, 0);
                    controller.delete(indexOf(request.lockId()));
                    controller.saveChanges();
                    yield ok("Устройство удалено");
                }
                case FILE_INFO -> {
                    requireArguments(request, 0);
                    yield ok(controller.inputFile().getFileName().toString());
                }
                case RELOAD -> reload(request);
                case SET_FILE -> {
                    requireArguments(request, 1);
                    controller.changeInputFile(storageFile(request.arguments().getFirst(), ".txt").toString());
                    yield ok("Файл изменён: " + controller.inputFile().getFileName());
                }
                case SAVE -> {
                    requireArguments(request, 0);
                    controller.saveChanges();
                    yield ok("Каталог сохранён");
                }
                case REPLACE_FILE -> replaceFile(request);
                case CSV_BEGIN -> csvBegin(request);
                case CSV_SAMPLE -> csvSample(request);
                case CSV_END -> {
                    requireArguments(request, 0);
                    csvSessions.remove(request.lockId());
                    yield ok("Экспорт завершён");
                }
                default -> perform(request);
            };
        } catch (IOException e) {
            return Response.error("Ошибка серверного файла; проверьте состояние каталога: " + e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Response.error(e.getMessage() == null ? "Ошибка операции" : e.getMessage());
        }
    }

    public synchronized List<LockState> states() {
        return Arrays.stream(controller.getAll()).map(LockService::state).toList();
    }

    public synchronized void refreshTelemetry() {
        Lock[] locks = controller.getAll();
        for (int i = 0; i < locks.length; i++) {
            Lock lock = locks[i];
            switch (lock) {
                case RemoteControlLock remote -> remote.refreshTelemetry();
                case BarrierLock barrier -> barrier.refreshTelemetry();
                case SafeLock safe -> safe.refreshTelemetry();
                default -> throw new IllegalStateException("Неизвестный тип замка");
            }
            controller.replace(i, lock);
        }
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
                case RENAME -> {
                    requireArguments(request, 1);
                    lock.rename(text(request.arguments().getFirst()));
                }
                case CHANGE_MANUFACTURER -> {
                    requireArguments(request, 1);
                    lock.changeManufacturer(text(request.arguments().getFirst()));
                }
                case CHANGE_MODEL -> {
                    requireArguments(request, 1);
                    lock.changeModel(text(request.arguments().getFirst()));
                }
                case CHANGE_MATERIAL -> {
                    requireArguments(request, 1);
                    lock.changeMaterial(text(request.arguments().getFirst()));
                }
                case CHANGE_KEY -> {
                    requireArguments(request, 1);
                    lock.changeKey(key(request.arguments().getFirst()));
                }
                case REMOTE_CONTROL -> {
                    if (flag(request)) remote(lock).enableRemoteControl();
                    else remote(lock).disableRemoteControl();
                }
                case AUTO_LOCK -> {
                    if (flag(request)) remote(lock).enableAutoLock();
                    else remote(lock).disableAutoLock();
                }
                case AUTOMATIC_MODE -> {
                    if (flag(request)) barrier(lock).enableAutomaticMode();
                    else barrier(lock).disableAutomaticMode();
                }
                case ALARM -> {
                    if (flag(request)) safe(lock).enableAlarm();
                    else safe(lock).disableAlarm();
                }
                case CHANGE_CODE -> {
                    requireArguments(request, 2);
                    safe(lock).changeAccessCode(request.arguments().getFirst(), text(request.arguments().get(1)));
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

    private Response add(Request request) throws IOException {
        List<String> a = request.arguments();
        if (a.isEmpty()) throw new IllegalArgumentException("Не указан тип");
        String type = a.getFirst();
        requireArguments(request, type.equals("safe") ? 7 : 6);
        String name = text(a.get(1));
        String manufacturer = text(a.get(2));
        String model = text(a.get(3));
        String material = text(a.get(4));
        StatusLock status = StatusLock.valueOf(a.get(5));
        Lock lock = switch (type) {
            case "remote" -> controller.remoteControl(name).manufacturer(manufacturer)
                    .model(model).material(material).status(status).build();
            case "barrier" -> controller.barrier(name).manufacturer(manufacturer)
                    .model(model).material(material).status(status).build();
            case "safe" -> controller.safe(name, text(a.get(6))).manufacturer(manufacturer)
                    .model(model).material(material).status(status).build();
            default -> throw new IllegalArgumentException("Неизвестный тип");
        };
        controller.add(lock);
        controller.saveChanges();
        return Response.ok("Устройство добавлено", List.of(state(lock)));
    }

    private Response reload(Request request) throws IOException {
        if (request.arguments().size() > 1) throw new IllegalArgumentException("Ожидается имя файла");
        Path previous = controller.inputFile();
        if (!request.arguments().isEmpty()) {
            Path next = storageFile(request.arguments().getFirst(), ".txt");
            controller.changeInputFile(next.toString());
        }
        try {
            LockFileReadResult result = controller.readInputFile();
            return ok("Прочитано объектов: %d; восстановлено: %d; свойств: %d; пропущено: %d"
                    .formatted(result.objectsFound(), result.objectsRestored(),
                            result.propertiesRead(), result.propertiesNotFound()));
        } catch (IOException | IllegalArgumentException e) {
            controller.changeInputFile(previous.toString());
            throw e;
        }
    }

    private Response replaceFile(Request request) throws IOException {
        requireArguments(request, 2);
        Path source = storageFile(request.arguments().getFirst(), ".txt");
        Path target = storageFile(request.arguments().get(1), ".txt");
        files.replaceFile(source, target);
        if (target.equals(controller.inputFile())) controller.readInputFile();
        return ok("Файл заменён: " + target.getFileName());
    }

    private Response csvBegin(Request request) throws IOException {
        requireArguments(request, 1);
        Path path = storageFile(request.arguments().getFirst(), ".csv");
        if (path.equals(controller.csvFile())) {
            throw new IllegalArgumentException("Выберите отдельный файл для периодического экспорта");
        }
        Instant now = Instant.now();
        csvSessions.values().removeIf(session -> session.lastSample().isBefore(now.minusSeconds(7200)));
        if (csvSessions.size() >= 32) throw new IllegalStateException("Слишком много экспортов");
        if (csvSessions.values().stream().anyMatch(session -> session.path().equals(path))) {
            throw new IllegalArgumentException("Этот CSV уже используется");
        }
        UUID id = UUID.randomUUID();
        csvSessions.put(id, new CsvSession(path, controller.getAll(), now));
        return ok(id.toString());
    }

    private Response csvSample(Request request) throws IOException {
        requireArguments(request, 0);
        CsvSession session = csvSessions.get(request.lockId());
        if (session == null) throw new IllegalArgumentException("Экспорт не найден");
        Lock[] current = controller.getAll();
        int count = files.appendCsvChanges(session.path(), session.previous(), current);
        csvSessions.put(request.lockId(), new CsvSession(session.path(), current, Instant.now()));
        return ok("Записано изменений: " + count);
    }

    private Path storageFile(String value, String extension) {
        Path input = Path.of(value);
        Path path = input.getNameCount() == 1 && !input.isAbsolute()
                ? storageDirectory.resolve(input) : input.toAbsolutePath().normalize();
        if (!storageDirectory.equals(path.getParent()) ||
                !path.getFileName().toString().endsWith(extension) ||
                Files.isSymbolicLink(path) ||
                (Files.exists(path) && !Files.isRegularFile(path))) {
            throw new IllegalArgumentException("Допустим только файл " + extension + " в серверном каталоге");
        }
        return path;
    }

    private static String text(String value) {
        if (value.isBlank() || value.length() > 1024 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Недопустимый текст свойства");
        }
        return value;
    }

    private static boolean flag(Request request) {
        requireArguments(request, 1);
        return switch (request.arguments().getFirst()) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Ожидается true или false");
        };
    }

    private static Response ok(String message) {
        return Response.ok(message, List.of());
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
