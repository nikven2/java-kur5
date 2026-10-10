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
import remotelock.lock.type.barrier.BarrierLockBuilder;
import remotelock.lock.type.remotecontrol.RemoteControlLockBuilder;
import remotelock.lock.type.safe.SafeLockBuilder;

public final class LockFileReader {
    private static final Pattern TYPE_PATTERN = Pattern.compile("^==\\s*([A-Za-z][A-Za-z0-9_]*)\\s*$");
    private static final Pattern FIELD_PATTERN = Pattern.compile("^([A-Za-z][A-Za-z0-9_-]*(?:\\.[A-Za-z][A-Za-z0-9_-]*)*)\\s*:\\s*(.*?)\\s*,\\s*$");

    private final LockFactory lockFactory;

    public LockFileReader(LockFactory lockFactory) {
        if (lockFactory == null) {
            throw new IllegalArgumentException("Фабрика замков не может быть null");
        }
        this.lockFactory = lockFactory;
    }

    public LockFileReadResult read(Reader source) throws IOException {
        if (source == null) {
            throw new IllegalArgumentException("Поток чтения не может быть null");
        }

        List<Lock> restoredLocks = new ArrayList<>();
        ParseContext context = new ParseContext();

        BufferedReader reader = source instanceof BufferedReader buffered
                ? buffered
                : new BufferedReader(source);

        String line;
        while ((line = reader.readLine()) != null) {
            this.processLine(line, context, restoredLocks);
        }

        this.finishCurrentObject(context, restoredLocks);

        return new LockFileReadResult(
                restoredLocks.toArray(Lock[]::new),
                context.objectsFound,
                context.propertiesRead,
                context.propertiesNotFound);
    }

    private void processLine(
            String line,
            ParseContext context,
            List<Lock> restoredLocks) {
        Matcher typeMatcher = TYPE_PATTERN.matcher(line.trim());
        if (typeMatcher.matches()) {
            this.finishCurrentObject(context, restoredLocks);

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
        String rawValue = fieldMatcher.group(2).trim();

        Set<String> supportedFields = LockParseState.supportedFields(context.state);
        if (!supportedFields.contains(fieldName) || context.fields.containsKey(fieldName)) {
            return;
        }

        String normalizedValue = normalizeField(fieldName, rawValue);
        if (normalizedValue == null) {
            return;
        }

        context.fields.put(fieldName, normalizedValue);
        context.propertiesRead++;
    }

    private void finishCurrentObject(
            ParseContext context,
            List<Lock> restoredLocks) {
        if (!LockParseState.isObject(context.state)) {
            return;
        }

        Set<String> supportedFields = LockParseState.supportedFields(context.state);
        context.propertiesNotFound += supportedFields.size() - context.fields.size();

        if (!context.fields.keySet().containsAll(LockParseState.requiredFields(context.state))) {
            context.state = LockParseState.Type.OUTSIDE_OBJECT;
            context.fields.clear();
            return;
        }

        try {
            Lock lock = this.restoreLock(context.state, context.fields);
            restoredLocks.add(lock);
        } catch (IllegalArgumentException exception) {
            // Запись найдена, но значения не позволяют восстановить корректный объект.
        }

        context.state = LockParseState.Type.OUTSIDE_OBJECT;
        context.fields.clear();
    }

    private Lock restoreLock(
            LockParseState.Type state,
            Map<String, String> fields) {
        String name = fields.get("name");
        String keyName = fields.get("key.name");
        UUID keyId = UUID.fromString(fields.get("key.id"));

        return switch (state) {
            case REMOTE_CONTROL_LOCK -> applyCommonFields(
                    this.lockFactory.restoreRemoteControl(name, keyName, keyId),
                    fields).build();
            case BARRIER_LOCK -> applyCommonFields(
                    this.lockFactory.restoreBarrier(name, keyName, keyId),
                    fields).build();
            case SAFE_LOCK -> applyCommonFields(
                    this.lockFactory.restoreSafe(
                            name,
                            fields.get("code"),
                            keyName,
                            keyId),
                    fields).build();
            default -> throw new IllegalArgumentException("Невозможно восстановить объект вне состояния замка");
        };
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

    private static String normalizeField(String fieldName, String value) {
        if (value.isBlank()) {
            return null;
        }

        try {
            return switch (fieldName) {
                case "key.id" -> UUID.fromString(value).toString();
                case "status" -> StatusLock.valueOf(value.toUpperCase(Locale.ROOT)).name();
                default -> value;
            };
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private static final class ParseContext {
        private LockParseState.Type state = LockParseState.Type.OUTSIDE_OBJECT;
        private final Map<String, String> fields = new HashMap<>();
        private int objectsFound;
        private int propertiesRead;
        private int propertiesNotFound;
    }
}
