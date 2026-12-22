package remotelock.console;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.ArrayList;
import java.time.Instant;

import remotelock.client.LockClient;
import remotelock.client.StatisticsReceiver;
import remotelock.lock.StatusLock;
import remotelock.protocol.*;

public final class ConsoleMenu {
    private static final int TELEMETRY_ROWS = 5;
    private static final int HEADER_ROWS = TELEMETRY_ROWS + 3;
    private final LockClient client;
    private final StatisticsReceiver statistics;
    private final ConsoleInput input = new ConsoleInput();
    private final Object display = new Object();
    private final boolean terminal = System.console() != null;
    private boolean mainMenuVisible;

    public ConsoleMenu(LockClient client, StatisticsReceiver statistics) {
        this.client = client;
        this.statistics = statistics;
    }

    public void run() throws IOException {
        Thread refresher = Thread.ofVirtual().start(this::refreshHeader);
        try {
            while (true) {
                try {
                    showMenu();
                    int command;
                    try {
                        command = input.readInt("Выберите действие: ", 0, 7);
                    } finally {
                        synchronized (display) {
                            mainMenuVisible = false;
                        }
                    }
                    switch (command) {
                        case 0 -> { return; }
                        case 1 -> {
                            LockState lock = selectLock();
                            if (lock != null) openLock(lock.id());
                        }
                        case 2 -> addLock();
                        case 3 -> deleteLock();
                        case 4 -> showStatistics();
                        case 5 -> printResult(client.request(Request.of(Command.RELOAD, null)));
                        case 6 -> printResult(client.request(Request.of(Command.SET_FILE, null,
                                input.readRequiredString("Имя серверного файла: "))));
                        case 7 -> printResult(client.request(Request.of(Command.SAVE, null)));
                    }
                    input.waitForEnter();
                } catch (IllegalStateException | IllegalArgumentException | IOException e) {
                    System.out.println(ConsoleFormatter.error(e.getMessage()));
                    input.waitForEnter();
                }
            }
        } finally {
            refresher.interrupt();
        }
    }

    private void showMenu() throws IOException {
        String file = require(client.request(Request.of(Command.FILE_INFO, null))).message();
        synchronized (display) {
            if (terminal) System.out.print("\033[H\033[2J");
            printHeader(statistics.latest(), false);
            System.out.println("СИСТЕМА УПРАВЛЕНИЯ ЗАМКАМИ — " + file);
            System.out.println("1. Выбрать устройство");
            System.out.println("2. Добавить устройство");
            System.out.println("3. Удалить устройство");
            System.out.println("4. Статистика (все устройства)");
            System.out.println("5. Перечитать серверный файл");
            System.out.println("6. Изменить имя серверного файла");
            System.out.println("7. Сохранить изменения");
            System.out.println("0. Выход");
            mainMenuVisible = true;
        }
    }

    private void refreshHeader() {
        Statistics previous = null;
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(200);
                Statistics current = statistics.latest();
                synchronized (display) {
                    if (terminal && mainMenuVisible && current != previous) {
                        // Only the reserved statistics rows change; leave the input cursor in place.
                        System.out.print("\033[s\033[H");
                        printHeader(current, true);
                        System.out.print("\033[u");
                        System.out.flush();
                        previous = current;
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void printHeader(Statistics snapshot, boolean overwrite) {
        List<String> lines = new ArrayList<>();
        if (snapshot == null) {
            lines.add("Ожидание UDP-статистики...");
        } else {
            lines.add("Статистика UDP: " + Instant.ofEpochMilli(snapshot.timestamp()));
            lines.add(counts(snapshot));
            snapshot.readings().stream().limit(TELEMETRY_ROWS)
                    .map(r -> r.name() + ": " + r.telemetry()).forEach(lines::add);
            if (snapshot.readings().size() > TELEMETRY_ROWS) {
                lines.add("Ещё " + (snapshot.readings().size() - TELEMETRY_ROWS) + " (пункт 4)");
            }
        }
        for (int i = 0; i < HEADER_ROWS; i++) {
            String line = i < lines.size() ? lines.get(i) : "";
            if (overwrite) System.out.print("\033[2K");
            System.out.println(line.length() > 78 ? line.substring(0, 75) + "..." : line);
        }
    }

    private static String counts(Statistics stats) {
        return "Замки: %d | Шлагбаумы: %d | Сейфы: %d | Заперто: %d"
                .formatted(stats.remoteCount(), stats.barrierCount(), stats.safeCount(), stats.lockedCount());
    }

    private void showStatistics() throws IOException {
        // Explicit detail request also works when UDP is not yet available.
        var stats = Statistics.from(list());
        System.out.println(counts(stats));
        System.out.println("Всего: " + stats.readings().size() +
                ", открыто: " + (stats.readings().size() - stats.lockedCount()));
        stats.readings().forEach(r -> System.out.println(r.name() + ": " + r.telemetry()));
    }

    private void openLock(UUID id) throws IOException {
        while (true) {
            LockState lock = require(client.request(Request.of(Command.GET, id))).locks().getFirst();
            printDetails(lock);
            System.out.println("1. Выполнить действие\n2. Изменить свойства\n3. Обновить информацию\n0. Назад");
            switch (input.readInt("Действие: ", 0, 3)) {
                case 0 -> { return; }
                case 1 -> useLock(lock);
                case 2 -> changeLock(lock);
                case 3 -> { }
            }
        }
    }

    private void addLock() throws IOException {
        System.out.println("1. Замок с удалённым управлением\n2. Шлагбаум\n3. Сейф\n0. Назад");
        int type = input.readInt("Тип: ", 0, 3);
        if (type == 0) return;
        var args = new ArrayList<String>();
        args.add(switch (type) { case 1 -> "remote"; case 2 -> "barrier"; default -> "safe"; });
        args.add(input.readRequiredString("Название: "));
        args.add(input.readRequiredString("Производитель: "));
        args.add(input.readRequiredString("Модель: "));
        args.add(input.readRequiredString("Материал: "));
        args.add(input.readInt("Состояние (1 — LOCKED, 2 — UNLOCKED): ", 1, 2) == 1
                ? StatusLock.LOCKED.name() : StatusLock.UNLOCKED.name());
        if (type == 3) args.add(input.readRequiredString("Код: "));
        printResult(client.request(new Request(Command.ADD, null, args)));
    }

    private void deleteLock() throws IOException {
        LockState lock = selectLock();
        if (lock != null && input.readInt("Удалить " + lock.name() + "? (1 — да, 0 — нет): ", 0, 1) == 1) {
            printResult(client.request(Request.of(Command.DELETE, lock.id())));
        }
    }

    private void changeLock(LockState lock) throws IOException {
        UUID id = lock.id();
        System.out.println("1. Название\n2. Производитель\n3. Модель\n4. Материал\n5. Ключ\n6. Специальные свойства\n0. Назад");
        Request request = switch (input.readInt("Свойство: ", 0, 6)) {
            case 1 -> Request.of(Command.RENAME, id, input.readRequiredString("Название: "));
            case 2 -> Request.of(Command.CHANGE_MANUFACTURER, id, input.readRequiredString("Производитель: "));
            case 3 -> Request.of(Command.CHANGE_MODEL, id, input.readRequiredString("Модель: "));
            case 4 -> Request.of(Command.CHANGE_MATERIAL, id, input.readRequiredString("Материал: "));
            case 5 -> Request.of(Command.CHANGE_KEY, id, readKey());
            case 6 -> specificProperty(lock);
            default -> null;
        };
        if (request != null) printResult(client.request(request));
    }

    private Request specificProperty(LockState lock) {
        UUID id = lock.id();
        return switch (lock.details()) {
            case LockState.Remote ignored -> {
                System.out.println("1. Вкл. удалённое управление\n2. Выкл. удалённое управление\n3. Вкл. автоблокировку\n4. Выкл. автоблокировку\n0. Назад");
                yield switch (input.readInt("Свойство: ", 0, 4)) {
                    case 1 -> Request.of(Command.REMOTE_CONTROL, id, "true");
                    case 2 -> Request.of(Command.REMOTE_CONTROL, id, "false");
                    case 3 -> Request.of(Command.AUTO_LOCK, id, "true");
                    case 4 -> Request.of(Command.AUTO_LOCK, id, "false");
                    default -> null;
                };
            }
            case LockState.Barrier ignored -> {
                System.out.println("1. Вкл. автоматический режим\n2. Выкл. автоматический режим\n0. Назад");
                yield switch (input.readInt("Свойство: ", 0, 2)) {
                    case 1 -> Request.of(Command.AUTOMATIC_MODE, id, "true");
                    case 2 -> Request.of(Command.AUTOMATIC_MODE, id, "false");
                    default -> null;
                };
            }
            case LockState.Safe ignored -> {
                System.out.println("1. Изменить код\n2. Вкл. сигнализацию\n3. Выкл. сигнализацию\n0. Назад");
                yield switch (input.readInt("Свойство: ", 0, 3)) {
                    case 1 -> Request.of(Command.CHANGE_CODE, id,
                            input.readRequiredString("Текущий код: "), input.readRequiredString("Новый код: "));
                    case 2 -> Request.of(Command.ALARM, id, "true");
                    case 3 -> Request.of(Command.ALARM, id, "false");
                    default -> null;
                };
            }
        };
    }

    private LockState selectLock() throws IOException {
        List<LockState> locks = list();
        for (int i = 0; i < locks.size(); i++) {
            System.out.printf("%d. %s%n", i + 1, locks.get(i).summary());
        }
        int number = input.readInt("Номер устройства (0 — назад): ", 0, locks.size());
        if (number == 0) return null;
        return require(client.request(Request.of(Command.GET, locks.get(number - 1).id())))
                .locks().getFirst();
    }

    private void useLock(LockState lock) throws IOException {
        UUID id = lock.id();
        Request request = switch (lock.details()) {
            case LockState.Remote ignored -> {
                System.out.println("1. Запереть ключом\n2. Открыть ключом\n3. Запереть удалённо\n4. Открыть удалённо\n0. Назад");
                yield switch (input.readInt("Действие: ", 0, 4)) {
                    case 1 -> Request.of(Command.LOCK, id, readKey());
                    case 2 -> Request.of(Command.UNLOCK, id, readKey());
                    case 3 -> Request.of(Command.REMOTE_LOCK, id);
                    case 4 -> Request.of(Command.REMOTE_UNLOCK, id);
                    default -> null;
                };
            }
            case LockState.Barrier ignored -> {
                System.out.println("1. Поднять\n2. Опустить\n3. Обработать автомобиль\n0. Назад");
                yield switch (input.readInt("Действие: ", 0, 3)) {
                    case 1 -> Request.of(Command.RAISE_BARRIER, id, readKey());
                    case 2 -> Request.of(Command.LOWER_BARRIER, id, readKey());
                    case 3 -> Request.of(Command.PROCESS_VEHICLE, id);
                    default -> null;
                };
            }
            case LockState.Safe ignored -> {
                System.out.println("1. Запереть\n2. Открыть ключом и кодом\n3. Сбросить блокировку\n0. Назад");
                yield switch (input.readInt("Действие: ", 0, 3)) {
                    case 1 -> Request.of(Command.LOCK, id, readKey());
                    case 2 -> Request.of(Command.UNLOCK, id, readKey(), input.readRequiredString("Код: "));
                    case 3 -> Request.of(Command.RESET_BLOCKING, id, input.readRequiredString("Код: "));
                    default -> null;
                };
            }
        };
        if (request != null) printResult(client.request(request));
    }

    private String readKey() throws IOException {
        var keys = new LinkedHashMap<UUID, String>();
        for (LockState lock : list()) keys.putIfAbsent(lock.keyId(), lock.keyName());
        var ids = List.copyOf(keys.keySet());
        if (ids.isEmpty()) throw new IllegalStateException("Нет доступных ключей");
        for (int i = 0; i < ids.size(); i++) {
            System.out.printf("%d. %s [%s]%n", i + 1, keys.get(ids.get(i)), ids.get(i));
        }
        return ids.get(input.readInt("Выберите ключ: ", 1, ids.size()) - 1).toString();
    }

    private List<LockState> list() throws IOException {
        return require(client.request(Request.of(Command.LIST, null))).locks();
    }

    public static Response require(Response response) {
        if (!response.success()) throw new IllegalStateException(response.message());
        return response;
    }

    private static void printResult(Response response) {
        System.out.println(response.success() ? ConsoleFormatter.success(response.message())
                : ConsoleFormatter.error(response.message()));
        response.locks().forEach(ConsoleMenu::printDetails);
    }

    public static void printDetails(LockState lock) {
        System.out.println(lock.summary());
        System.out.printf("Производитель: %s; модель: %s; материал: %s%n",
                lock.manufacturer(), lock.model(), lock.material());
        System.out.printf("Ключ: %s [%s]%n", lock.keyName(), lock.keyId());
        switch (lock.details()) {
            case LockState.Remote r -> System.out.printf(
                    "Удалённое управление: %s; автоблокировка: %s; батарея: %d%%; сигнал: %d%%; операций: %d%n",
                    r.remoteControl(), r.autoLock(), r.battery(), r.signal(), r.operations());
            case LockState.Barrier b -> System.out.printf(
                    "Автоматический режим: %s; автомобиль: %s; препятствие: %s; температура: %d°C; проезды: %d%n",
                    b.automaticMode(), b.vehicle(), b.obstacle(), b.temperature(), b.passages());
            case LockState.Safe s -> System.out.printf(
                    "Сигнализация: %s; блокировка: %s; попытки: %d; вибрация: %d%n",
                    s.alarm(), s.blocked(), s.attempts(), s.vibration());
        }
    }
}
