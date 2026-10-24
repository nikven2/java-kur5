package remotelock.file;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import remotelock.lock.Lock;
import remotelock.lock.LockFactory;
import remotelock.lock.StatusLock;
import remotelock.lock.type.barrier.BarrierLock;
import remotelock.lock.type.barrier.BarrierLockBuilder;
import remotelock.lock.type.remotecontrol.RemoteControlLock;
import remotelock.lock.type.remotecontrol.RemoteControlLockBuilder;
import remotelock.lock.type.safe.SafeLock;
import remotelock.lock.type.safe.SafeLockBuilder;

public final class LockFileReader {
    private static final Pattern TYPE_PATTERN =
            Pattern.compile("^==\\s*([A-Za-z][A-Za-z0-9_]*)\\s*$");
    private static final Pattern FIELD_PATTERN =
            Pattern.compile(
                    "^([A-Za-z][A-Za-z0-9_-]*(?:\\.[A-Za-z][A-Za-z0-9_-]*)*)"
                            + "\\s*:\\s*(.*?)\\s*,\\s*$");

    private final LockFactory lockFactory;

    public LockFileReader(LockFactory lockFactory) {
        if (lockFactory == null) {
            throw new IllegalArgumentException(
                    "Фабрика замков не может быть null");
        }

        this.lockFactory = lockFactory;
    }

    public LockFileReadResult read(Reader source) throws IOException {
        if (source == null) {
            throw new IllegalArgumentException(
                    "Поток чтения не может быть null");
        }

        BufferedReader reader = source instanceof BufferedReader buffered
                ? buffered
                : new BufferedReader(source);

        List<Lock> locks = new ArrayList<>();
        ParseContext context = new ParseContext();

        String line;
        while ((line = reader.readLine()) != null) {
            processLine(line, context, locks);
        }

        finishObject(context, locks);

        return new LockFileReadResult(
                locks.toArray(Lock[]::new),
                context.objectsFound,
                context.propertiesRead,
                context.propertiesNotFound);
    }

    private void processLine(
            String line,
            ParseContext context,
            List<Lock> locks) {
        Matcher typeMatcher = TYPE_PATTERN.matcher(line.trim());
        if (typeMatcher.matches()) {
            finishObject(context, locks);
            context.fields.clear();
            context.state = LockParseState.fromTypeName(typeMatcher.group(1));

            if (LockParseState.isObject(context.state)) {
                context.objectsFound++;
            }
            return;
        }

        if (!LockParseState.isObject(context.state)) {
            return;
        }

        Matcher fieldMatcher = FIELD_PATTERN.matcher(line.trim());
        if (!fieldMatcher.matches()) {
            return;
        }

        String fieldName = fieldMatcher.group(1).toLowerCase(Locale.ROOT);
        if (!LockParseState.supportedFields(context.state)
                .contains(fieldName)
                || context.fields.containsKey(fieldName)) {
            return;
        }

        String value = normalizeField(
                fieldName,
                fieldMatcher.group(2).trim());
        if (value == null) {
            return;
        }

        context.fields.put(fieldName, value);
        context.propertiesRead++;
    }

    private void finishObject(
            ParseContext context,
            List<Lock> locks) {
        if (!LockParseState.isObject(context.state)) {
            return;
        }

        Set<String> supportedFields =
                LockParseState.supportedFields(context.state);
        context.propertiesNotFound +=
                supportedFields.size() - context.fields.size();

        if (context.fields.keySet()
                .containsAll(LockParseState.requiredFields(context.state))) {
            try {
                locks.add(restoreLock(context.state, context.fields));
            } catch (IllegalArgumentException ignored) {
            }
        }

        context.state = LockParseState.Type.OUTSIDE_OBJECT;
        context.fields.clear();
    }

    private Lock restoreLock(
            LockParseState.Type type,
            Map<String, String> fields) {
        UUID id = UUID.fromString(fields.get("id"));
        String name = fields.get("name");
        String keyName = fields.get("key.name");
        UUID keyId = UUID.fromString(fields.get("key.id"));

        return switch (type) {
            case REMOTE_CONTROL_LOCK ->
                    restoreRemoteControl(id, name, keyName, keyId, fields);
            case BARRIER_LOCK ->
                    restoreBarrier(id, name, keyName, keyId, fields);
            case SAFE_LOCK ->
                    restoreSafe(id, name, keyName, keyId, fields);
            default -> throw new IllegalArgumentException(
                    "Невозможно восстановить объект вне состояния замка");
        };
    }

    private RemoteControlLock restoreRemoteControl(
            UUID id,
            String name,
            String keyName,
            UUID keyId,
            Map<String, String> fields) {
        RemoteControlLock lock = applyCommonFields(
                this.lockFactory.restoreRemoteControl(
                        id,
                        name,
                        keyName,
                        keyId),
                fields)
                .build();

        if (booleanField(fields, "remote_control_enabled")) {
            lock.enableRemoteControl();
        }

        if (booleanField(fields, "auto_lock_enabled")) {
            lock.enableAutoLock();
        }

        return lock;
    }

    private BarrierLock restoreBarrier(
            UUID id,
            String name,
            String keyName,
            UUID keyId,
            Map<String, String> fields) {
        BarrierLock lock = applyCommonFields(
                this.lockFactory.restoreBarrier(
                        id,
                        name,
                        keyName,
                        keyId),
                fields)
                .build();

        if (booleanField(fields, "automatic_mode_enabled")) {
            lock.enableAutomaticMode();
        }

        return lock;
    }

    private SafeLock restoreSafe(
            UUID id,
            String name,
            String keyName,
            UUID keyId,
            Map<String, String> fields) {
        SafeLock lock = applyCommonFields(
                this.lockFactory.restoreSafe(
                        id,
                        name,
                        fields.get("code"),
                        keyName,
                        keyId),
                fields)
                .build();

        if (fields.containsKey("alarm_enabled")
                && !booleanField(fields, "alarm_enabled")) {
            lock.disableAlarm();
        }

        return lock;
    }

    private static RemoteControlLockBuilder applyCommonFields(
            RemoteControlLockBuilder builder,
            Map<String, String> fields) {
        if (fields.containsKey("manufacturer")) {
            builder.manufacturer(fields.get("manufacturer"));
        }
        if (fields.containsKey("model")) {
            builder.model(fields.get("model"));
        }
        if (fields.containsKey("material")) {
            builder.material(fields.get("material"));
        }
        if (fields.containsKey("status")) {
            builder.status(StatusLock.valueOf(fields.get("status")));
        }
        return builder;
    }

    private static BarrierLockBuilder applyCommonFields(
            BarrierLockBuilder builder,
            Map<String, String> fields) {
        if (fields.containsKey("manufacturer")) {
            builder.manufacturer(fields.get("manufacturer"));
        }
        if (fields.containsKey("model")) {
            builder.model(fields.get("model"));
        }
        if (fields.containsKey("material")) {
            builder.material(fields.get("material"));
        }
        if (fields.containsKey("status")) {
            builder.status(StatusLock.valueOf(fields.get("status")));
        }
        return builder;
    }

    private static SafeLockBuilder applyCommonFields(
            SafeLockBuilder builder,
            Map<String, String> fields) {
        if (fields.containsKey("manufacturer")) {
            builder.manufacturer(fields.get("manufacturer"));
        }
        if (fields.containsKey("model")) {
            builder.model(fields.get("model"));
        }
        if (fields.containsKey("material")) {
            builder.material(fields.get("material"));
        }
        if (fields.containsKey("status")) {
            builder.status(StatusLock.valueOf(fields.get("status")));
        }
        return builder;
    }

    private static boolean booleanField(
            Map<String, String> fields,
            String name) {
        return Boolean.parseBoolean(fields.getOrDefault(name, "false"));
    }

    private static String normalizeField(String fieldName, String value) {
        if (value.isBlank()) {
            return null;
        }

        try {
            return switch (fieldName) {
                case "id", "key.id" -> UUID.fromString(value).toString();
                case "status" ->
                        StatusLock.valueOf(value.toUpperCase(Locale.ROOT)).name();
                case "remote_control_enabled",
                        "auto_lock_enabled",
                        "automatic_mode_enabled",
                        "alarm_enabled" -> normalizeBoolean(value);
                default -> value;
            };
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static String normalizeBoolean(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return "true";
        }

        if ("false".equalsIgnoreCase(value)) {
            return "false";
        }

        throw new IllegalArgumentException(
                "Булево значение должно быть true или false");
    }

    private static final class ParseContext {
        private LockParseState.Type state =
                LockParseState.Type.OUTSIDE_OBJECT;
        private final Map<String, String> fields = new HashMap<>();
        private int objectsFound;
        private int propertiesRead;
        private int propertiesNotFound;
    }
}
