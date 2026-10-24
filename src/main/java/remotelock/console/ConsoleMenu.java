package remotelock.console;

import remotelock.controller.LockController;
import remotelock.file.LockFileReadResult;
import remotelock.lock.key.Key;
import remotelock.lock.Lock;
import remotelock.lock.key.KeyUtils;
import remotelock.lock.StatusLock;
import remotelock.lock.type.barrier.BarrierLock;
import remotelock.lock.type.remotecontrol.RemoteControlLock;
import remotelock.lock.type.safe.SafeLock;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class ConsoleMenu {
    private static final String DIVIDER = "─".repeat(90);
    private static final String CLEAR_SCREEN = "\033[H\033[2J";

    private final LockController controller;
    private final ConsoleInput input;

    public ConsoleMenu(LockController controller) {
        this.controller = controller;
        this.input = new ConsoleInput();
    }

    public void run() {
        while (true) {
            clearScreen();
            printWelcome();
            printMainMenu();

            int command = this.input.readInt("Выберите действие: ", 0, 7);

            try {
                switch (command) {
                    case 1 -> this.selectLock();
                    case 2 -> this.addLock();
                    case 3 -> this.deleteLock();
                    case 4 -> this.showStatistics();
                    case 5 -> this.readFromFile();
                    case 6 -> this.changeInputFile();
                    case 7 -> this.saveChanges();
                    case 0 -> {
                        clearScreen();
                        this.printGoodbye();
                        return;
                    }
                    default -> throw new IllegalStateException("Неизвестная команда: " + command);
                }
            } catch (IllegalArgumentException | IllegalStateException exception) {
                System.out.println();
                System.out.println(ConsoleFormatter.error(exception.getMessage()));
                this.input.waitForEnter();
            }
        }
    }

    private void printWelcome() {
        System.out.println(ConsoleFormatter.banner("╔" + "═".repeat(88) + "╗"));
        System.out.println(ConsoleFormatter.banner("║                              СИСТЕМА УПРАВЛЕНИЯ ЗАМКАМИ                             ║"));
        System.out.println(ConsoleFormatter.banner("╚" + "═".repeat(88) + "╝"));
        System.out.println();
    }

    private void printMainMenu() {
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println(ConsoleFormatter.menuItem(1, "Выбрать устройство"));
        System.out.println(ConsoleFormatter.menuItem(2, "Добавить устройство"));
        System.out.println(ConsoleFormatter.menuItem(3, "Удалить устройство"));
        System.out.println(ConsoleFormatter.menuItem(4, "Статистика"));
        System.out.println(ConsoleFormatter.menuItem(5, "Прочитать устройства из файла"));
        System.out.println(ConsoleFormatter.menuItem(6, "Изменить файл чтения/сохранения"));
        System.out.println(ConsoleFormatter.menuItem(7, "Сохранить изменения в файл"));
        System.out.println("Текущий файл: " + ConsoleFormatter.value(this.controller.inputFile().toString()));
        System.out.println("CSV лог: " + ConsoleFormatter.value(this.controller.csvFile().toString()));
        System.out.println(ConsoleFormatter.menuItem(0, "Выйти из программы"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
    }

    private void selectLock() {
        if (this.controller.size() == 0) {
            clearScreen();
            System.out.println(ConsoleFormatter.warning("Каталог пуст."));
            this.input.waitForEnter();
            return;
        }

        clearScreen();
        this.printLockList("ВЫБОР УСТРОЙСТВА");

        int number = this.input.readInt("Номер устройства (0 — назад): ", 0, this.controller.size());
        if (number == 0) {
            return;
        }

        this.openLock(number - 1);
    }

    private void openLock(int index) {
        Lock lock = this.controller.get(index);

        while (true) {
            clearScreen();
            this.printSelectedLock(lock);
            System.out.println();
            System.out.println(ConsoleFormatter.menuItem(1, "Выполнить действие"));
            System.out.println(ConsoleFormatter.menuItem(2, "Изменить свойства"));
            System.out.println(ConsoleFormatter.menuItem(3, "Подробная информация"));
            System.out.println(ConsoleFormatter.menuItem(0, "Назад к списку устройств"));
            System.out.println(ConsoleFormatter.divider(DIVIDER));

            int command = this.input.readInt("Выберите действие: ", 0, 3);

            if (command == 0) {
                return;
            }

            try {
                switch (command) {
                    case 1 -> {
                        clearScreen();
                        String message = this.useLock(lock);
                        this.controller.update(index, lock);

                        if (message != null) {
                            System.out.println();
                            System.out.println(ConsoleFormatter.success(message));
                            this.input.waitForEnter();
                        }
                    }
                    case 2 -> {
                        clearScreen();
                        boolean changed = this.changeLock(lock);
                        this.controller.update(index, lock);

                        if (changed) {
                            System.out.println();
                            System.out.println(ConsoleFormatter.success("Изменения применены в каталоге."));
                            this.input.waitForEnter();
                        }
                    }
                    case 3 -> {
                        clearScreen();
                        this.printLockDetails(lock);
                        System.out.println();
                        this.input.waitForEnter();
                    }
                    default -> throw new IllegalStateException("Неизвестная команда: " + command);
                }
            } catch (IllegalArgumentException | IllegalStateException exception) {
                this.controller.replace(index, lock);
                System.out.println();
                System.out.println(ConsoleFormatter.error(exception.getMessage()));
                this.input.waitForEnter();
            } catch (IOException exception) {
                System.out.println();
                System.out.println(ConsoleFormatter.error(
                        "Не удалось записать изменение в CSV: "
                                + exception.getMessage()));
                this.input.waitForEnter();
            }
        }
    }

    private String useLock(Lock lock) {
        System.out.println(ConsoleFormatter.heading("ДЕЙСТВИЯ: " + lock.name()));
        System.out.println(ConsoleFormatter.divider(DIVIDER));

        if (lock instanceof RemoteControlLock remoteLock) {
            return this.useRemoteControlLock(remoteLock);
        }

        if (lock instanceof BarrierLock barrierLock) {
            return this.useBarrierLock(barrierLock);
        }

        if (lock instanceof SafeLock safeLock) {
            return this.useSafeLock(safeLock);
        }

        return this.useBaseLock(lock);
    }

    private String useBaseLock(Lock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Запереть"));
        System.out.println(ConsoleFormatter.menuItem(2, "Разблокировать"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int action = this.input.readInt("Выберите действие: ", 0, 2);

        return switch (action) {
            case 1 -> {
                lock.lock(this.readKey());
                yield "Устройство заперто.";
            }
            case 2 -> {
                lock.unlock(this.readKey());
                yield "Устройство разблокировано.";
            }
            case 0 -> null;
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        };
    }

    private String useRemoteControlLock(RemoteControlLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Запереть локально"));
        System.out.println(ConsoleFormatter.menuItem(2, "Разблокировать локально"));
        System.out.println(ConsoleFormatter.menuItem(3, "Запереть удалённо"));
        System.out.println(ConsoleFormatter.menuItem(4, "Разблокировать удалённо"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int action = this.input.readInt("Выберите действие: ", 0, 4);

        return switch (action) {
            case 1 -> {
                lock.lock(this.readKey());
                yield "Замок заперт.";
            }
            case 2 -> {
                lock.unlock(this.readKey());
                yield "Замок разблокирован.";
            }
            case 3 -> {
                lock.remoteLock();
                yield "Удалённая команда выполнена: замок заперт.";
            }
            case 4 -> {
                lock.remoteUnlock();
                yield "Удалённая команда выполнена: замок разблокирован.";
            }
            case 0 -> null;
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        };
    }

    private String useBarrierLock(BarrierLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Поднять шлагбаум"));
        System.out.println(ConsoleFormatter.menuItem(2, "Опустить шлагбаум"));
        System.out.println(ConsoleFormatter.menuItem(3, "Обработать появление автомобиля"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int action = this.input.readInt("Выберите действие: ", 0, 3);

        return switch (action) {
            case 1 -> {
                lock.raiseBarrier(this.readKey());
                yield "Шлагбаум поднят.";
            }
            case 2 -> {
                lock.lowerBarrier(this.readKey());
                yield "Шлагбаум опущен.";
            }
            case 3 -> {
                lock.processVehicle();
                yield lock.vehicleDetected()
                        ? "Автомобиль обнаружен и обработан."
                        : "Автомобиль не обнаружен.";
            }
            case 0 -> null;
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        };
    }

    private String useSafeLock(SafeLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Запереть сейф"));
        System.out.println(ConsoleFormatter.menuItem(2, "Разблокировать сейф по коду"));
        System.out.println(ConsoleFormatter.menuItem(3, "Сбросить блокировку ввода кода"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int action = this.input.readInt("Выберите действие: ", 0, 3);

        return switch (action) {
            case 1 -> {
                lock.lock(this.readKey());
                yield "Сейф заперт.";
            }
            case 2 -> {
                lock.unlock(
                        this.readKey(),
                        this.input.readRequiredString("Код доступа: "));
                yield "Сейф разблокирован.";
            }
            case 3 -> {
                lock.resetBlocking(this.input.readRequiredString("Код доступа: "));
                yield "Блокировка ввода кода сброшена.";
            }
            case 0 -> null;
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        };
    }

    private boolean changeLock(Lock lock) {
        System.out.println(ConsoleFormatter.heading("СВОЙСТВА: " + lock.name()));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println(ConsoleFormatter.menuItem(1, "Изменить название"));
        System.out.println(ConsoleFormatter.menuItem(2, "Изменить производителя"));
        System.out.println(ConsoleFormatter.menuItem(3, "Изменить модель"));
        System.out.println(ConsoleFormatter.menuItem(4, "Изменить материал"));
        System.out.println(ConsoleFormatter.menuItem(5, "Изменить ключ"));
        System.out.println(ConsoleFormatter.menuItem(6, "Специальные свойства"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int action = this.input.readInt("Выберите изменение: ", 0, 6);

        switch (action) {
            case 1 -> lock.rename(this.input.readRequiredString("Новое название: "));
            case 2 -> lock.changeManufacturer(this.input.readRequiredString("Новый производитель: "));
            case 3 -> lock.changeModel(this.input.readRequiredString("Новая модель: "));
            case 4 -> lock.changeMaterial(this.input.readRequiredString("Новый материал: "));
            case 5 -> lock.changeKey(this.readKey());
            case 6 -> {
                return this.changeSpecificProperties(lock);
            }
            case 0 -> {
                return false;
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }

        return true;
    }

    private boolean changeSpecificProperties(Lock lock) {
        clearScreen();
        System.out.println(ConsoleFormatter.heading("СПЕЦИАЛЬНЫЕ СВОЙСТВА: " + lock.name()));
        System.out.println(ConsoleFormatter.divider(DIVIDER));

        if (lock instanceof RemoteControlLock remoteLock) {
            return this.changeRemoteControlLock(remoteLock);
        }

        if (lock instanceof BarrierLock barrierLock) {
            return this.changeBarrierLock(barrierLock);
        }

        if (lock instanceof SafeLock safeLock) {
            return this.changeSafeLock(safeLock);
        }

        throw new IllegalStateException("Для этого типа замка нет специальных свойств.");
    }

    private boolean changeRemoteControlLock(RemoteControlLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Включить удалённое управление"));
        System.out.println(ConsoleFormatter.menuItem(2, "Выключить удалённое управление"));
        System.out.println(ConsoleFormatter.menuItem(3, "Включить автоблокировку"));
        System.out.println(ConsoleFormatter.menuItem(4, "Выключить автоблокировку"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int action = this.input.readInt("Выберите изменение: ", 0, 4);

        switch (action) {
            case 1 -> lock.enableRemoteControl();
            case 2 -> lock.disableRemoteControl();
            case 3 -> lock.enableAutoLock();
            case 4 -> lock.disableAutoLock();
            case 0 -> {
                return false;
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }

        return true;
    }

    private boolean changeBarrierLock(BarrierLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Включить автоматический режим"));
        System.out.println(ConsoleFormatter.menuItem(2, "Выключить автоматический режим"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int action = this.input.readInt("Выберите изменение: ", 0, 2);

        switch (action) {
            case 1 -> lock.enableAutomaticMode();
            case 2 -> lock.disableAutomaticMode();
            case 0 -> {
                return false;
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }

        return true;
    }

    private boolean changeSafeLock(SafeLock lock) {
        System.out.println(ConsoleFormatter.menuItem(1, "Изменить код доступа"));
        System.out.println(ConsoleFormatter.menuItem(2, "Включить сигнализацию"));
        System.out.println(ConsoleFormatter.menuItem(3, "Выключить сигнализацию"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int action = this.input.readInt("Выберите изменение: ", 0, 3);

        switch (action) {
            case 1 -> lock.changeAccessCode(
                    this.input.readRequiredString("Текущий код: "),
                    this.input.readRequiredString("Новый код: "));
            case 2 -> lock.enableAlarm();
            case 3 -> lock.disableAlarm();
            case 0 -> {
                return false;
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }

        return true;
    }

    private void addLock() {
        clearScreen();
        System.out.println(ConsoleFormatter.heading("ДОБАВЛЕНИЕ УСТРОЙСТВА"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println(ConsoleFormatter.menuItem(1, "Замок с удалённым управлением"));
        System.out.println(ConsoleFormatter.menuItem(2, "Шлагбаум"));
        System.out.println(ConsoleFormatter.menuItem(3, "Замок для сейфа"));
        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));

        int type = this.input.readInt("Выберите тип: ", 0, 3);
        if (type == 0) {
            return;
        }

        String name = this.input.readRequiredString("Название: ");
        String manufacturer = this.input.readRequiredString("Производитель: ");
        String model = this.input.readRequiredString("Модель: ");
        String material = this.input.readRequiredString("Материал: ");
        StatusLock status = this.readStatus();

        Lock lock = switch (type) {
            case 1 -> this.controller
                    .remoteControl(name)
                    .manufacturer(manufacturer)
                    .model(model)
                    .material(material)
                    .status(status)
                    .build();
            case 2 -> this.controller
                    .barrier(name)
                    .manufacturer(manufacturer)
                    .model(model)
                    .material(material)
                    .status(status)
                    .build();
            case 3 -> this.controller
                    .safe(
                            name,
                            this.input.readRequiredString("Код доступа: "))
                    .manufacturer(manufacturer)
                    .model(model)
                    .material(material)
                    .status(status)
                    .build();
            default -> throw new IllegalStateException("Неизвестный тип замка: " + type);
        };

        this.controller.add(lock);
        System.out.println();
        System.out.println(ConsoleFormatter.success(
                "Устройство «" + lock.name() + "» добавлено. ID: " + lock.id()));
        this.input.waitForEnter();
    }

    private void deleteLock() {
        if (this.controller.size() == 0) {
            clearScreen();
            System.out.println(ConsoleFormatter.warning("Каталог пуст."));
            this.input.waitForEnter();
            return;
        }

        clearScreen();
        this.printLockList("УДАЛЕНИЕ УСТРОЙСТВА");

        int number = this.input.readInt("Номер устройства (0 — назад): ", 0, this.controller.size());
        if (number == 0) {
            return;
        }

        int index = number - 1;
        Lock lock = this.controller.get(index);

        System.out.println();
        System.out.println(ConsoleFormatter.warning(
                "Будет удалено устройство «" + lock.name() + "» (ID: " + lock.id() + ")."));
        int confirmation = this.input.readInt("Удалить? 1 — да, 0 — нет: ", 0, 1);

        if (confirmation == 0) {
            return;
        }

        this.controller.delete(index);
        System.out.println(ConsoleFormatter.success("Устройство удалено."));
        this.input.waitForEnter();
    }

    private void readFromFile() {
        clearScreen();
        System.out.println(ConsoleFormatter.heading("ЧТЕНИЕ ИЗ ФАЙЛА"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println("Файл: " + ConsoleFormatter.value(this.controller.inputFile().toString()));
        System.out.println();

        try {
            LockFileReadResult result = this.controller.readInputFile();

            System.out.println(ConsoleFormatter.success("Чтение завершено."));
            System.out.println("Найдено объектов: " + ConsoleFormatter.value(result.objectsFound()));
            System.out.println("Восстановлено объектов: " + ConsoleFormatter.value(result.objectsRestored()));
            System.out.println("Успешно прочитано свойств: " + ConsoleFormatter.value(result.propertiesRead()));
            System.out.println("Свойств не найдено: " + ConsoleFormatter.value(result.propertiesNotFound()));
        } catch (IOException exception) {
            System.out.println(ConsoleFormatter.error(
                    "Не удалось прочитать файл: " + exception.getMessage()));
        }

        this.input.waitForEnter();
    }

    private void changeInputFile() {
        clearScreen();
        System.out.println(ConsoleFormatter.heading("ИЗМЕНЕНИЕ ФАЙЛА ЧТЕНИЯ"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println("Текущий файл: " + ConsoleFormatter.value(this.controller.inputFile().toString()));
        System.out.println();

        String fileName = this.input.readRequiredString("Новое имя или путь к файлу: ");
        this.controller.changeInputFile(fileName);

        System.out.println(ConsoleFormatter.success(
                "Файл чтения изменён на: " + this.controller.inputFile()));
        this.input.waitForEnter();
    }

    private void saveChanges() {
        clearScreen();
        System.out.println(ConsoleFormatter.heading("СОХРАНЕНИЕ ИЗМЕНЕНИЙ"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println(
                "Файл объектов: "
                        + ConsoleFormatter.value(
                                this.controller.inputFile().toString()));
        System.out.println(
                "CSV лог: "
                        + ConsoleFormatter.value(
                                this.controller.csvFile().toString()));
        System.out.println();

        try {
            this.controller.saveChanges();

            System.out.println(ConsoleFormatter.success(
                    "Каталог сохранён в файл."));
        } catch (IOException exception) {
            System.out.println(ConsoleFormatter.error(
                    "Не удалось сохранить изменения: "
                            + exception.getMessage()));
        }

        this.input.waitForEnter();
    }

    private void showStatistics() {
        clearScreen();

        int locked = this.controller.countByStatus(StatusLock.LOCKED);
        int unlocked = this.controller.countByStatus(StatusLock.UNLOCKED);

        System.out.println(ConsoleFormatter.heading("СТАТИСТИКА"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println("Всего устройств: " + ConsoleFormatter.value(this.controller.size()));
        System.out.println("В состоянии LOCKED: " + ConsoleFormatter.value(locked));
        System.out.println("В состоянии UNLOCKED: " + ConsoleFormatter.value(unlocked));
        System.out.println();
        this.input.waitForEnter();
    }

    private void printLockList(String title) {
        Lock[] locks = this.controller.getAll();

        System.out.println(ConsoleFormatter.heading(title));
        System.out.println(ConsoleFormatter.divider(DIVIDER));

        for (int index = 0; index < locks.length; index++) {
            Lock lock = locks[index];
            System.out.printf(
                    "%s %s [ID: %s] — %s, %s%n",
                    ConsoleFormatter.index(index + 1),
                    ConsoleFormatter.lockName(lock.name()),
                    ConsoleFormatter.value(lock.id()),
                    this.lockType(lock),
                    ConsoleFormatter.value(this.formatStatus(lock)));
        }

        System.out.println(ConsoleFormatter.menuItem(0, "Назад"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
    }

    private void printSelectedLock(Lock lock) {
        System.out.println(ConsoleFormatter.heading("ВЫБРАННОЕ УСТРОЙСТВО"));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println("Название: " + ConsoleFormatter.lockName(lock.name()));
        System.out.println("ID: " + ConsoleFormatter.value(lock.id()));
        System.out.println("Тип: " + ConsoleFormatter.value(this.lockType(lock)));
        System.out.println("Состояние: " + ConsoleFormatter.value(this.formatStatus(lock)));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
    }

    private void printLockDetails(Lock lock) {
        System.out.println(ConsoleFormatter.heading("ПОДРОБНАЯ ИНФОРМАЦИЯ: " + lock.name()));
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println("ID: " + ConsoleFormatter.value(lock.id()));
        System.out.println("Тип: " + ConsoleFormatter.value(this.lockType(lock)));
        System.out.println("Состояние: " + ConsoleFormatter.value(this.formatStatus(lock)));
        System.out.println("Производитель: " + ConsoleFormatter.value(lock.manufacturer()));
        System.out.println("Модель: " + ConsoleFormatter.value(lock.model()));
        System.out.println("Материал: " + ConsoleFormatter.value(lock.material()));

        System.out.println("Ключ: " + ConsoleFormatter.value(lock.key().id() + " — " + lock.key().name()));

        if (lock instanceof RemoteControlLock remoteLock) {
            System.out.println("Удалённое управление: " + this.enabled(remoteLock.remoteControlEnabled()));
            System.out.println("Автоблокировка: " + this.enabled(remoteLock.autoLockEnabled()));
            System.out.println("Батарея: " + ConsoleFormatter.value(remoteLock.batteryLevel()) + "%");
            System.out.println("Сигнал: " + ConsoleFormatter.value(remoteLock.signalLevel()) + "%");
            System.out.println("Удалённых операций: " + ConsoleFormatter.value(remoteLock.remoteOperationsCount()));
        } else if (lock instanceof BarrierLock barrierLock) {
            System.out.println("Автоматический режим: " + this.enabled(barrierLock.automaticModeEnabled()));
            System.out.println("Автомобиль: " + this.detected(barrierLock.vehicleDetected()));
            System.out.println("Препятствие: " + this.detected(barrierLock.obstacleDetected()));
            System.out.println("Температура двигателя: " + ConsoleFormatter.value(barrierLock.motorTemperature()) + "°C");
            System.out.println("Проездов: " + ConsoleFormatter.value(barrierLock.passageCount()));
        } else if (lock instanceof SafeLock safeLock) {
            System.out.println("Сигнализация: " + this.enabled(safeLock.alarmEnabled()));
            System.out.println("Блокировка ввода кода: " + this.enabled(safeLock.blocked()));
            System.out.println("Неудачных попыток: " + ConsoleFormatter.value(safeLock.failedAttempts()));
            System.out.println("Уровень вибрации: " + ConsoleFormatter.value(safeLock.vibrationLevel()));
        }

        System.out.println(ConsoleFormatter.divider(DIVIDER));
    }

    private Key readKey() {
        List<Key> keys = this.availableKeys();

        if (keys.isEmpty()) {
            throw new IllegalStateException("Нет доступных ключей");
        }

        System.out.println("Доступные ключи:");
        for (int index = 0; index < keys.size(); index++) {
            Key key = keys.get(index);
            System.out.println(ConsoleFormatter.menuItem(
                    index + 1,
                    key.name() + " [" + key.id() + "]"));
        }

        int number = this.input.readInt("Выберите ключ: ", 1, keys.size());
        return keys.get(number - 1);
    }

    private List<Key> availableKeys() {
        List<Key> keys = new ArrayList<>();

        for (Lock lock : this.controller.getAll()) {
            Key key = lock.key();

            boolean alreadyAdded = keys.stream()
                    .anyMatch(existing -> KeyUtils.matches(existing, key));

            if (!alreadyAdded) {
                keys.add(key);
            }
        }

        return keys;
    }

    private StatusLock readStatus() {
        System.out.println(ConsoleFormatter.menuItem(1, "LOCKED"));
        System.out.println(ConsoleFormatter.menuItem(2, "UNLOCKED"));

        int value = this.input.readInt("Начальное состояние: ", 1, 2);
        return value == 1 ? StatusLock.LOCKED : StatusLock.UNLOCKED;
    }

    private String lockType(Lock lock) {
        if (lock instanceof RemoteControlLock) {
            return "замок с удалённым управлением";
        }
        if (lock instanceof BarrierLock) {
            return "шлагбаум";
        }
        if (lock instanceof SafeLock) {
            return "сейфовый замок";
        }
        return lock.getClass().getSimpleName();
    }

    private String formatStatus(Lock lock) {
        if (lock instanceof BarrierLock) {
            return lock.isLocked() ? "опущен" : "поднят";
        }

        if (lock instanceof SafeLock) {
            return lock.isLocked() ? "заперт" : "открыт";
        }

        return lock.isLocked() ? "заперт" : "открыт";
    }

    private String enabled(boolean value) {
        return value ? "да" : "нет";
    }

    private String detected(boolean value) {
        return value ? "обнаружен" : "не обнаружен";
    }

    private void printGoodbye() {
        System.out.println(ConsoleFormatter.banner("╔" + "═".repeat(88) + "╗"));
        System.out.println(ConsoleFormatter.banner("║                              Работа программы завершена.                              ║"));
        System.out.println(ConsoleFormatter.banner("╚" + "═".repeat(88) + "╝"));
    }

    private static void clearScreen() {
        System.out.print(CLEAR_SCREEN);
        System.out.flush();
    }
}
