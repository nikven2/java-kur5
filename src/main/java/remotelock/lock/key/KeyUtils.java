package remotelock.lock.key;

import java.util.UUID;

public final class KeyUtils {
    private KeyUtils() {
    }

    public static boolean matches(Key first, Key second) {
        if (first == second) {
            return true;
        }

        if (first == null || second == null) {
            return false;
        }

        return first.id().equals(second.id());
    }

    public static boolean matches(UUID expectedId, Key key) {
        if (expectedId == null || key == null) {
            return false;
        }

        return expectedId.equals(key.id());
    }
}
