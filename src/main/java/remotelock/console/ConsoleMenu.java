package remotelock.console;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

import remotelock.client.LockClient;
import remotelock.protocol.*;

public final class ConsoleMenu {
    private final LockClient client;
    private final ConsoleInput input = new ConsoleInput();

    public ConsoleMenu(LockClient client) {
        this.client = client;
    }

    public void run() throws IOException {
        while (true) {
            System.out.println("\nСИСТЕМА УПРАВЛЕНИЯ ЗАМКАМИ");
            System.out.println("1. Список устройств и действия\n0. Выход");
            if (input.readInt("Выберите действие: ", 0, 1) == 0) return;
            try {
                LockState lock = selectLock();
                if (lock != null) {
                    printDetails(lock);
                    useLock(lock);
                }
            } catch (IllegalStateException | IllegalArgumentException | IOException e) {
                System.out.println(ConsoleFormatter.error(e.getMessage()));
            }
        }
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
