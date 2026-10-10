package remotelock.lock;

import remotelock.lock.key.Key;
import remotelock.lock.key.KeyUtils;

public abstract class Lock {
    private static final String DEFAULT_PROPERTY_VALUE = "Не указано";
    private static int countInitLock = 0;

    private final int id;

    protected String lockName;
    protected StatusLock status;

    private String manufacturer;
    private String model;
    private String material;
    private Key key;

    protected Lock(String name, Key key) {
        this(
                name,
                DEFAULT_PROPERTY_VALUE,
                DEFAULT_PROPERTY_VALUE,
                DEFAULT_PROPERTY_VALUE,
                key);
    }

    protected Lock(
            String name,
            String manufacturer,
            String model,
            String material,
            Key key) {
        this.id = getNewId();
        this.lockName = requireText(name, "Имя замка");
        this.status = StatusLock.UNLOCKED;
        this.manufacturer = requireText(manufacturer, "Производитель");
        this.model = requireText(model, "Модель");
        this.material = requireText(material, "Материал");
        this.key = requireKey(key);
    }

    protected Lock(Lock lock) {
        this.id = lock.id;
        this.lockName = lock.lockName;
        this.status = lock.status;
        this.manufacturer = lock.manufacturer;
        this.model = lock.model;
        this.material = lock.material;
        this.key = lock.key;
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

    public final Key key() {
        return this.key;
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

    public final Lock changeKey(Key key) {
        this.key = requireKey(key);
        return this;
    }

    public Lock lock(Key key) {
        requireValidKey(key);
        lockInternal();
        return this;
    }

    public Lock unlock(Key key) {
        requireValidKey(key);
        unlockInternal();
        return this;
    }

    public final boolean acceptsKey(Key key) {
        return KeyUtils.matches(this.key, key);
    }

    public final String checkState() {
        return "ID=" + this.id
                + ", название=" + this.lockName
                + ", состояние=" + (this.isLocked() ? "заблокирован" : "разблокирован")
                + ", производитель=" + this.manufacturer
                + ", модель=" + this.model
                + ", материал=" + this.material
                + ", ключ=" + this.key.name();
    }

    protected final void requireValidKey(Key key) {
        if (!acceptsKey(requireKey(key))) {
            throw new IllegalArgumentException("Этот ключ не подходит к устройству");
        }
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

    private static Key requireKey(Key key) {
        if (key == null) {
            throw new IllegalArgumentException("Ключ не может быть null");
        }
        return key;
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " не может быть пустым");
        }

        return value.trim();
    }
}
