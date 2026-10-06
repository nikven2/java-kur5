package remotelock.console;

import remotelock.catalog.LockCatalog;
import remotelock.lock.Lock;
import remotelock.lock.StatusLock;
import remotelock.lock.type.BarrierLock;
import remotelock.lock.type.RemoteControlLock;
import remotelock.lock.type.SafeLock;

public final class ConsoleMenu {
    private static final String DIVIDER = "─".repeat(90);

    private final LockCatalog catalog;
    private final ConsoleInput input;

    public ConsoleMenu(LockCatalog catalog) {
        this.catalog = catalog;
        this.input = new ConsoleInput();
    }

    public void run() {
        this.printWelcome();

        while (true) {
            this.printMainMenu();
            int command = this.input.readInt("Выберите действие: ", 0, 6);

            try {
                switch (command) {
                    case 1 -> this.showLocks();
                    case 2 -> this.changeLock();
                    case 3 -> this.useLock();
                    case 4 -> this.addLock();
                    case 5 -> this.deleteLock();
                    case 6 -> this.calculateParameter();
                    case 0 -> {
                        this.printGoodbye();
                        return;
                    }
                    default -> throw new IllegalStateException("Неизвестная команда: " + command);
                }
            } catch (IllegalArgumentException | IllegalStateException exception) {
                System.out.println(ConsoleFormatter.error(exception.getMessage()));
            }
        }
    }

    private void printWelcome() {
        System.out.println();
        System.out.println(ConsoleFormatter.banner("╔" + "═".repeat(88) + "╗"));
        System.out.println(ConsoleFormatter.banner("║                              СИСТЕМА УПРАВЛЕНИЯ ЗАМКАМИ                             ║"));
        System.out.println(ConsoleFormatter.banner("╚" + "═".repeat(88) + "╝"));
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println(ConsoleFormatter.menuItem(1, "Показать все замки"));
        System.out.println(ConsoleFormatter.menuItem(2, "Изменить свойства замка"));
        System.out.println(ConsoleFormatter.menuItem(3, "Выполнить действие с замком"));
        System.out.println(ConsoleFormatter.menuItem(4, "Добавить замок"));
        System.out.println(ConsoleFormatter.menuItem(5, "Удалить замок"));
        System.out.println(ConsoleFormatter.menuItem(6, "Вычислить количество замков по состоянию"));
        System.out.println(ConsoleFormatter.menuItem(0, "Выйти из программы"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
    }

    private void showLocks() {
        Lock[] locks = this.catalog.getAll();

        System.out.println();
        System.out.println(ConsoleFormatter.heading("ЗАМКИ"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));

        if (locks.length == 0) {
            System.out.println(ConsoleFormatter.warning("Каталог пуст."));
            return;
        }

        for (int index = 0; index < locks.length; index++) {
            this.printLock(index + 1, locks[index]);
        }
    }

    private void printLock(int number, Lock lock) {
        System.out.printf(
                "%s %s [ID: %s, %s] — %s%n",
                ConsoleFormatter.index(number),
                ConsoleFormatter.lockName(lock.name()),
                ConsoleFormatter.value(lock.id()),
                this.lockType(lock),
                ConsoleFormatter.status(lock.status()));

        System.out.printf(
                "   производитель: %s, модель: %s, материал: %s, ключи: %s%n",
                ConsoleFormatter.value(lock.manufacturer()),
                ConsoleFormatter.value(lock.model()),
                ConsoleFormatter.value(lock.material()),
                ConsoleFormatter.value(this.formatKeys(lock.keys())));

        if (lock instanceof RemoteControlLock remoteLock) {
            System.out.printf(
                    "   удалённое управление: %s, автоблокировка: %s, батарея: %s%%, сигнал: %s%%, удалённых операций: %s%n",
                    this.enabled(remoteLock.remoteControlEnabled()),
                    this.enabled(remoteLock.autoLockEnabled()),
                    ConsoleFormatter.value(remoteLock.batteryLevel()),
                    ConsoleFormatter.value(remoteLock.signalLevel()),
                    ConsoleFormatter.value(remoteLock.remoteOperationsCount()));
            return;
        }

        if (lock instanceof BarrierLock barrierLock) {
            System.out.printf(
                    "   автоматический режим: %s, автомобиль: %s, препятствие: %s, температура двигателя: %s°C, проездов: %s%n",
                    this.enabled(barrierLock.automaticModeEnabled()),
                    this.detected(barrierLock.vehicleDetected()),
                    this.detected(barrierLock.obstacleDetected()),
                    ConsoleFormatter.value(barrierLock.motorTemperature()),
                    ConsoleFormatter.value(barrierLock.passageCount()));
            return;
        }

        if (lock instanceof SafeLock safeLock) {
            System.out.printf(
                    "   сигнализация: %s, блокировка: %s, неудачных попыток: %s, вибрация: %s%n",
                    this.enabled(safeLock.alarmEnabled()),
                    this.enabled(safeLock.blocked()),
                    ConsoleFormatter.value(safeLock.failedAttempts()),
                    ConsoleFormatter.value(safeLock.vibrationLevel()));
        }
    }

    private void changeLock() {
        int index = this.readLockIndex("Номер изменяемого замка (0 — отмена): ");

        if (index == -1) {
            return;
        }

        Lock lock = this.catalog.getById(index);

        System.out.println();
        System.out.println(ConsoleFormatter.heading("ИЗМЕНЕНИЕ СВОЙСТВ"));
        System.out.println(ConsoleFormatter.menuItem(1, "Изменить название"));
        System.out.println(ConsoleFormatter.menuItem(2, "Изменить производителя"));
        System.out.println(ConsoleFormatter.menuItem(3, "Изменить модель"));
        System.out.println(ConsoleFormatter.menuItem(4, "Изменить материал"));
        System.out.println(ConsoleFormatter.menuItem(5, "Заменить основной ключ"));
        System.out.println(ConsoleFormatter.menuItem(6, "Добавить ключ"));
        System.out.println(ConsoleFormatter.menuItem(7, "Удалить ключ"));
        System.out.println(ConsoleFormatter.menuItem(8, "Изменить специальные свойства"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите изменение: ", 0, 8);

        switch (action) {
            case 1 -> lock.rename(this.input.readRequiredString("Новое название: "));
            case 2 -> lock.changeManufacturer(this.input.readRequiredString("Новый производитель: "));
            case 3 -> lock.changeModel(this.input.readRequiredString("Новая модель: "));
            case 4 -> lock.changeMaterial(this.input.readRequiredString("Новый материал: "));
            case 5 -> lock.replaceKey(this.input.readRequiredString("Новый основной ключ: "));
            case 6 -> lock.addKey(this.input.readRequiredString("Добавляемый ключ: "));
            case 7 -> lock.removeKey(this.input.readRequiredString("Удаляемый ключ: "));
            case 8 -> this.changeSpecificProperties(lock);
            case 0 -> {
                return;
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }

        this.catalog.replace(index, lock);
        System.out.println(ConsoleFormatter.success("Изменения сохранены."));
    }

    private void changeSpecificProperties(Lock lock) {
        if (lock instanceof RemoteControlLock remoteLock) {
            this.changeRemoteControlLock(remoteLock);
            return;
        }

        if (lock instanceof BarrierLock barrierLock) {
            this.changeBarrierLock(barrierLock);
            return;
        }

        if (lock instanceof SafeLock safeLock) {
            this.changeSafeLock(safeLock);
            return;
        }

        throw new IllegalStateException("Для этого типа замка нет специальных свойств.");
    }

    private void changeRemoteControlLock(RemoteControlLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Включить удалённое управление"));
        System.out.println(ConsoleFormatter.menuItem(2, "Выключить удалённое управление"));
        System.out.println(ConsoleFormatter.menuItem(3, "Включить автоблокировку"));
        System.out.println(ConsoleFormatter.menuItem(4, "Выключить автоблокировку"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите изменение: ", 0, 4);

        switch (action) {
            case 1 -> lock.enableRemoteControl();
            case 2 -> lock.disableRemoteControl();
            case 3 -> lock.enableAutoLock();
            case 4 -> lock.disableAutoLock();
            case 0 -> {
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }
    }

    private void changeBarrierLock(BarrierLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Включить автоматический режим"));
        System.out.println(ConsoleFormatter.menuItem(2, "Выключить автоматический режим"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите изменение: ", 0, 2);

        switch (action) {
            case 1 -> lock.enableAutomaticMode();
            case 2 -> lock.disableAutomaticMode();
            case 0 -> {
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }
    }

    private void changeSafeLock(SafeLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Изменить код доступа"));
        System.out.println(ConsoleFormatter.menuItem(2, "Включить сигнализацию"));
        System.out.println(ConsoleFormatter.menuItem(3, "Выключить сигнализацию"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите изменение: ", 0, 3);

        switch (action) {
            case 1 -> lock.changeAccessCode(
                    this.input.readRequiredString("Текущий код: "),
                    this.input.readRequiredString("Новый код: "));
            case 2 -> lock.enableAlarm();
            case 3 -> lock.disableAlarm();
            case 0 -> {
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }
    }

    private void useLock() {
        int index = this.readLockIndex("Номер замка (0 — отмена): ");

        if (index == -1) {
            return;
        }

        Lock lock = this.catalog.getById(index);

        try {
            System.out.println(ConsoleFormatter.menuItem(1, "Проверить состояние замка"));
            System.out.println(ConsoleFormatter.menuItem(2, "Выполнить функциональное действие"));
            System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

            int action = this.input.readInt("Выберите действие: ", 0, 2);

            if (action == 0) {
                return;
            }

            if (action == 1) {
                System.out.println(ConsoleFormatter.value(lock.checkState()));
                return;
            }

            if (lock instanceof RemoteControlLock remoteLock) {
                this.useRemoteControlLock(remoteLock);
            } else if (lock instanceof BarrierLock barrierLock) {
                this.useBarrierLock(barrierLock);
            } else if (lock instanceof SafeLock safeLock) {
                this.useSafeLock(safeLock);
            } else {
                this.useBaseLock(lock);
            }
        } finally {
            this.catalog.replace(index, lock);
        }
    }

    private void useBaseLock(Lock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Запереть"));
        System.out.println(ConsoleFormatter.menuItem(2, "Разблокировать"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите действие: ", 0, 2);

        switch (action) {
            case 1 -> lock.lock();
            case 2 -> lock.unlock();
            case 0 -> {
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }
    }

    private void useRemoteControlLock(RemoteControlLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Удалённо запереть"));
        System.out.println(ConsoleFormatter.menuItem(2, "Удалённо разблокировать"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите действие: ", 0, 2);

        switch (action) {
            case 1 -> lock.remoteLock();
            case 2 -> lock.remoteUnlock();
            case 0 -> {
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }
    }

    private void useBarrierLock(BarrierLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Поднять шлагбаум"));
        System.out.println(ConsoleFormatter.menuItem(2, "Опустить шлагбаум"));
        System.out.println(ConsoleFormatter.menuItem(3, "Обработать появление автомобиля"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите действие: ", 0, 3);

        switch (action) {
            case 1 -> lock.raiseBarrier();
            case 2 -> lock.lowerBarrier();
            case 3 -> lock.processVehicle();
            case 0 -> {
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }
    }

    private void useSafeLock(SafeLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Запереть сейф"));
        System.out.println(ConsoleFormatter.menuItem(2, "Разблокировать сейф по коду"));
        System.out.println(ConsoleFormatter.menuItem(3, "Сбросить блокировку по коду"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите действие: ", 0, 3);

        switch (action) {
            case 1 -> lock.lock();
            case 2 -> lock.unlock(this.input.readRequiredString("Код доступа: "));
            case 3 -> lock.resetBlocking(this.input.readRequiredString("Код доступа: "));
            case 0 -> {
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }
    }

    private void addLock() {
        System.out.println();
        System.out.println(ConsoleFormatter.heading("ДОБАВЛЕНИЕ ЗАМКА"));
        System.out.println(ConsoleFormatter.menuItem(1, "Замок с удалённым управлением"));
        System.out.println(ConsoleFormatter.menuItem(2, "Шлагбаум"));
        System.out.println(ConsoleFormatter.menuItem(3, "Замок для сейфа"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int type = this.input.readInt("Выберите тип: ", 0, 3);

        if (type == 0) {
            return;
        }

        String name = this.input.readRequiredString("Название: ");
        String manufacturer = this.input.readRequiredString("Производитель: ");
        String model = this.input.readRequiredString("Модель: ");
        String material = this.input.readRequiredString("Материал: ");
        String[] keys = this.readKeys();

        Lock lock = switch (type) {
            case 1 -> new RemoteControlLock(name, manufacturer, model, material, keys);
            case 2 -> new BarrierLock(name, manufacturer, model, material, keys);
            case 3 -> new SafeLock(
                    name,
                    manufacturer,
                    model,
                    material,
                    this.input.readRequiredString("Код доступа: "),
                    keys);
            default -> throw new IllegalStateException("Неизвестный тип замка: " + type);
        };

        StatusLock status = this.readStatus();
        if (status == StatusLock.LOCKED) {
            lock.lock();
        }

        this.catalog.add(lock);
        System.out.println(ConsoleFormatter.success("Замок добавлен. ID: " + lock.id()));
    }

    private void deleteLock() {
        int index = this.readLockIndex("Номер удаляемого замка (0 — отмена): ");

        if (index == -1) {
            return;
        }

        Lock lock = this.catalog.getById(index);
        this.catalog.delete(index);
        System.out.println(ConsoleFormatter.success(
                "Замок «" + lock.name() + "» (ID: " + lock.id() + ") удалён."));
    }

    private void calculateParameter() {
        int locked = this.catalog.countByStatus(StatusLock.LOCKED);
        int unlocked = this.catalog.countByStatus(StatusLock.UNLOCKED);

        System.out.println();
        System.out.println(ConsoleFormatter.heading("РАСЧЁТ ПАРАМЕТРА"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println("Всего замков: " + ConsoleFormatter.value(this.catalog.size()));
        System.out.println("Заблокировано: " + ConsoleFormatter.value(locked));
        System.out.println("Разблокировано: " + ConsoleFormatter.value(unlocked));
    }

    private int readLockIndex(String prompt) {
        if (this.catalog.size() == 0) {
            System.out.println(ConsoleFormatter.warning("Каталог пуст."));
            return -1;
        }

        this.showLocks();
        int number = this.input.readInt(prompt, 0, this.catalog.size());
        return number == 0 ? -1 : number - 1;
    }

    private String[] readKeys() {
        int count = this.input.readInt("Количество ключей: ", 0, 10);
        String[] keys = new String[count];

        for (int index = 0; index < count; index++) {
            keys[index] = this.input.readRequiredString(
                    "Ключ " + (index + 1) + ": ");
        }

        return keys;
    }

    private StatusLock readStatus() {
        System.out.println(ConsoleFormatter.menuItem(1, "Заблокирован"));
        System.out.println(ConsoleFormatter.menuItem(2, "Разблокирован"));

        int value = this.input.readInt("Начальное состояние: ", 1, 2);
        return value == 1 ? StatusLock.LOCKED : StatusLock.UNLOCKED;
    }

    private String formatKeys(String[] keys) {
        return keys.length == 0 ? "нет" : String.join(", ", keys);
    }

    private String lockType(Lock lock) {
        if (lock instanceof RemoteControlLock) {
            return "удалённый замок";
        }
        if (lock instanceof BarrierLock) {
            return "шлагбаум";
        }
        if (lock instanceof SafeLock) {
            return "сейфовый замок";
        }
        return lock.getClass().getSimpleName();
    }

    private String enabled(boolean value) {
        return value ? "да" : "нет";
    }

    private String detected(boolean value) {
        return value ? "обнаружен" : "не обнаружен";
    }

    private void printGoodbye() {
        System.out.println();
        System.out.println(ConsoleFormatter.banner("╔" + "═".repeat(88) + "╗"));
        System.out.println(ConsoleFormatter.banner("║                              Работа программы завершена.                              ║"));
        System.out.println(ConsoleFormatter.banner("╚" + "═".repeat(88) + "╝"));
    }
}
