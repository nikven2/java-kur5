package remotelock.file;

import java.util.Set;

final class LockParseState {
    enum Type {
        OUTSIDE_OBJECT,
        INVALID_OBJECT,
        REMOTE_CONTROL_LOCK,
        BARRIER_LOCK,
        SAFE_LOCK
    }

    private static final Set<String> COMMON_REQUIRED_FIELDS = Set.of(
            "id",
            "name",
            "key.name",
            "key.id");

    private LockParseState() {
    }

    static Type fromTypeName(String typeName) {
        return switch (typeName) {
            case "RemoteControlLock" -> Type.REMOTE_CONTROL_LOCK;
            case "BarrierLock" -> Type.BARRIER_LOCK;
            case "SafeLock" -> Type.SAFE_LOCK;
            default -> Type.INVALID_OBJECT;
        };
    }

    static boolean isObject(Type state) {
        return state == Type.REMOTE_CONTROL_LOCK
                || state == Type.BARRIER_LOCK
                || state == Type.SAFE_LOCK;
    }

    static Set<String> supportedFields(Type state) {
        return switch (state) {
            case REMOTE_CONTROL_LOCK -> Set.of(
                    "id",
                    "name",
                    "key.name",
                    "key.id",
                    "manufacturer",
                    "model",
                    "material",
                    "status",
                    "remote_control_enabled",
                    "auto_lock_enabled");
            case BARRIER_LOCK -> Set.of(
                    "id",
                    "name",
                    "key.name",
                    "key.id",
                    "manufacturer",
                    "model",
                    "material",
                    "status",
                    "automatic_mode_enabled");
            case SAFE_LOCK -> Set.of(
                    "id",
                    "name",
                    "key.name",
                    "key.id",
                    "manufacturer",
                    "model",
                    "material",
                    "status",
                    "code",
                    "alarm_enabled");
            default -> Set.of();
        };
    }

    static Set<String> requiredFields(Type state) {
        if (state == Type.SAFE_LOCK) {
            return Set.of("id", "name", "key.name", "key.id", "code");
        }

        if (state == Type.REMOTE_CONTROL_LOCK || state == Type.BARRIER_LOCK) {
            return COMMON_REQUIRED_FIELDS;
        }

        return Set.of();
    }
}
