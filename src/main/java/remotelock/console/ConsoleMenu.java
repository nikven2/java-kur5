package remotelock.console;

import remotelock.catalog.LockCatalog;
import remotelock.lock.Lock;
import remotelock.lock.RemoteControlLock;
import remotelock.lock.StatusLock;

public final class ConsoleMenu {
    private static final String DIVIDER = "─".repeat(54);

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
            int command = this.input.readInt("Выберите действие: ", 0, 5);

            switch (command) {
                case 1 -> this.showLocks();
                case 2 -> this.changeLock();
                case 3 -> this.addLock();
                case 4 -> this.deleteLock();
                case 5 -> this.calculateParameter();
                case 0 -> {
                    this.printGoodbye();
                    return;
                }
                default -> throw new IllegalStateException("Неизвестная команда: " + command);
            }
        }
    }

    private void printWelcome() {
        System.out.println();
        System.out.println(ConsoleFormatter.banner("╔" + "═".repeat(52) + "╗"));
        System.out.println(ConsoleFormatter.banner("║           СИСТЕМА УПРАВЛЕНИЯ ЗАМКАМИ               ║"));
        System.out.println(ConsoleFormatter.banner("╚" + "═".repeat(52) + "╝"));
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println(ConsoleFormatter.divider(DIVIDER));
        System.out.println(ConsoleFormatter.menuItem(1, "Показать все замки"));
        System.out.println(ConsoleFormatter.menuItem(2, "Изменить замок"));
        System.out.println(ConsoleFormatter.menuItem(3, "Добавить замок"));
        System.out.println(ConsoleFormatter.menuItem(4, "Удалить замок"));
        System.out.println(ConsoleFormatter.menuItem(5, "Вычислить количество замков по состоянию"));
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
            Lock lock = locks[index];
            System.out.printf(
                    "%s %s — %s%n",
                    ConsoleFormatter.index(index + 1),
                    ConsoleFormatter.lockName(lock.name()),
                    ConsoleFormatter.status(lock.status()));
        }
    }

    private void changeLock() {
        int index = this.readLockIndex("Номер изменяемого замка (0 — отмена): ");

        if (index == -1) {
            return;
        }

        Lock lock = this.catalog.getById(index);

        System.out.println();
        System.out.println(ConsoleFormatter.menuItem(1, "Изменить название"));
        System.out.println(ConsoleFormatter.menuItem(2, "Заблокировать"));
        System.out.println(ConsoleFormatter.menuItem(3, "Разблокировать"));
        System.out.println(ConsoleFormatter.menuItem(0, "Отмена"));

        int action = this.input.readInt("Выберите изменение: ", 0, 3);

        switch (action) {
            case 1 -> lock.rename(this.input.readRequiredString("Новое название: "));
            case 2 -> lock.lock();
            case 3 -> lock.unlock();
            case 0 -> {
                return;
            }
            default -> throw new IllegalStateException("Неизвестное действие: " + action);
        }

        this.catalog.replace(index, lock);
        System.out.println(ConsoleFormatter.success("Изменения сохранены."));
    }

    private void addLock() {
        String name = this.input.readRequiredString("Название нового замка: ");
        StatusLock status = this.readStatus();

        this.catalog.add(new RemoteControlLock(name, status));
        System.out.println(ConsoleFormatter.success("Замок добавлен."));
    }

    private void deleteLock() {
        int index = this.readLockIndex("Номер удаляемого замка (0 — отмена): ");

        if (index == -1) {
            return;
        }

        String name = this.catalog.getById(index).name();
        this.catalog.delete(index);
        System.out.println(ConsoleFormatter.success("Замок «" + name + "» удалён."));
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

    private StatusLock readStatus() {
        System.out.println(ConsoleFormatter.menuItem(1, "Заблокирован"));
        System.out.println(ConsoleFormatter.menuItem(2, "Разблокирован"));

        int value = this.input.readInt("Начальное состояние: ", 1, 2);
        return value == 1 ? StatusLock.LOCKED : StatusLock.UNLOCKED;
    }

    private void printGoodbye() {
        System.out.println();
        System.out.println(ConsoleFormatter.banner("╔" + "═".repeat(52) + "╗"));
        System.out.println(ConsoleFormatter.banner("║          Работа программы завершена.             ║"));
        System.out.println(ConsoleFormatter.banner("╚" + "═".repeat(52) + "╝"));
    }
}
