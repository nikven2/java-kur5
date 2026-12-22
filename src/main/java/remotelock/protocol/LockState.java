package remotelock.protocol;

import java.util.UUID;

import remotelock.lock.StatusLock;

public record LockState(
        UUID id, String name, String manufacturer, String model, String material,
        UUID keyId, String keyName, StatusLock status, Details details) {

    public sealed interface Details permits Remote, Barrier, Safe {
    }

    public record Remote(boolean remoteControl, boolean autoLock, int battery,
                         int signal, int operations) implements Details {
    }

    public record Barrier(boolean automaticMode, boolean vehicle, boolean obstacle,
                          int temperature, int passages) implements Details {
    }

    public record Safe(boolean alarm, boolean blocked, int attempts,
                       int vibration) implements Details {
    }

    public String type() {
        return switch (details) {
            case Remote ignored -> "RemoteControlLock";
            case Barrier ignored -> "BarrierLock";
            case Safe ignored -> "SafeLock";
        };
    }

    public String summary() {
        return "%s [%s] — %s, %s".formatted(name, id, type(), status);
    }
}
