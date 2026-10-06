package remotelock.lock;

import java.util.Arrays;

public abstract class Lock {
    private static final String DEFAULT_PROPERTY_VALUE = "Не указано";
    private static int countInitLock = 0;

    private final int id;

    protected String lockName;
    protected StatusLock status;

    private String manufacturer;
    private String model;
    private String material;
    private String[] keys;

    protected Lock(String name) {
        this(
                name,
                DEFAULT_PROPERTY_VALUE,
                DEFAULT_PROPERTY_VALUE,
                DEFAULT_PROPERTY_VALUE);
    }

    protected Lock(
            String name,
            String manufacturer,
            String model,
            String material,
            String... keys) {
        this.id = getNewId();
        this.lockName = requireText(name, "Имя замка");
        this.status = StatusLock.UNLOCKED;
        this.manufacturer = requireText(manufacturer, "Производитель");
        this.model = requireText(model, "Модель");
        this.material = requireText(material, "Материал");
        this.keys = copyAndValidateKeys(keys);
    }

    protected Lock(Lock lock) {
        this.id = lock.id;
        this.lockName = lock.lockName;
        this.status = lock.status;
        this.manufacturer = lock.manufacturer;
        this.model = lock.model;
        this.material = lock.material;
        this.keys = lock.keys.clone();
    }

    public final int id() {
        return this.id;
    }

    public final String name() {
        return this.lockName;
    }

    public final String manufacturer() {
        return this.manufacturer;
    }

    public final String model() {
        return this.model;
    }

    public final String material() {
        return this.material;
    }

    public final String[] keys() {
        return this.keys.clone();
    }

    public final StatusLock status() {
        return this.status;
    }

    public final boolean isLocked() {
        return this.status == StatusLock.LOCKED;
    }

    public final Lock rename(String name) {
        this.lockName = requireText(name, "Имя замка");
        return this;
    }

    public final Lock changeManufacturer(String manufacturer) {
        this.manufacturer = requireText(manufacturer, "Производитель");
        return this;
    }

    public final Lock changeModel(String model) {
        this.model = requireText(model, "Модель");
        return this;
    }

    public final Lock changeMaterial(String material) {
        this.material = requireText(material, "Материал");
        return this;
    }

    public abstract Lock lock();

    public abstract Lock unlock();

    public final Lock replaceKey(String newKey) {
        String validatedKey = requireText(newKey, "Ключ");

        if (this.keys.length == 0) {
            this.keys = new String[] { validatedKey };
        } else {
            this.keys[0] = validatedKey;
        }

        return this;
    }

    public final Lock addKey(String key) {
        String validatedKey = requireText(key, "Ключ");

        if (this.hasKey(validatedKey)) {
            throw new IllegalArgumentException("Такой ключ уже существует");
        }

        this.keys = Arrays.copyOf(this.keys, this.keys.length + 1);
        this.keys[this.keys.length - 1] = validatedKey;

        return this;
    }

    public final Lock removeKey(String key) {
        String validatedKey = requireText(key, "Ключ");
        int index = indexOfKey(validatedKey);

        if (index == -1) {
            throw new IllegalArgumentException("Ключ не найден");
        }

        String[] updatedKeys = new String[this.keys.length - 1];
        System.arraycopy(this.keys, 0, updatedKeys, 0, index);
        System.arraycopy(
                this.keys,
                index + 1,
                updatedKeys,
                index,
                this.keys.length - index - 1);

        this.keys = updatedKeys;
        return this;
    }

    public final boolean hasKey(String key) {
        return indexOfKey(requireText(key, "Ключ")) != -1;
    }

    public final String checkState() {
        return "ID=" + this.id
                + ", название=" + this.lockName
                + ", состояние=" + (this.isLocked() ? "заблокирован" : "разблокирован")
                + ", производитель=" + this.manufacturer
                + ", модель=" + this.model
                + ", материал=" + this.material
                + ", ключей=" + this.keys.length;
    }

    protected final void lockInternal() {
        this.status = StatusLock.LOCKED;
    }

    protected final void unlockInternal() {
        this.status = StatusLock.UNLOCKED;
    }

    public abstract Lock clone();

    private static int getNewId() {
        return countInitLock++;
    }

    private static String[] copyAndValidateKeys(String[] keys) {
        if (keys == null) {
            throw new IllegalArgumentException("Список ключей не может быть null");
        }

        String[] copy = keys.clone();
        for (int index = 0; index < copy.length; index++) {
            copy[index] = requireText(copy[index], "Ключ");
        }

        return copy;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " не может быть пустым");
        }

        return value.trim();
    }

    private int indexOfKey(String key) {
        for (int index = 0; index < this.keys.length; index++) {
            if (this.keys[index].equals(key)) {
                return index;
            }
        }

        return -1;
    }
}
