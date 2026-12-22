package remotelock.protocol;

import java.util.List;
import java.util.UUID;
import remotelock.lock.StatusLock;

public record Statistics(long timestamp, List<Reading> readings) {
    public Statistics {
        readings = List.copyOf(readings);
    }

    public record Reading(UUID id, String name, StatusLock status, LockState.Details details) {
        public String telemetry() {
            return switch (details) {
                case LockState.Remote r -> "батарея=%d%%, сигнал=%d%%".formatted(r.battery(), r.signal());
                case LockState.Barrier b -> "темп.=%d°C, авто=%s, препятствие=%s"
                        .formatted(b.temperature(), b.vehicle(), b.obstacle());
                case LockState.Safe s -> "вибрация=%d".formatted(s.vibration());
            };
        }
    }

    public static Statistics from(List<LockState> locks) {
        return new Statistics(System.currentTimeMillis(), locks.stream().map(lock ->
                new Reading(lock.id(), lock.name(), lock.status(), lock.details())).toList());
    }

    public long remoteCount() {
        return readings.stream().filter(r -> r.details() instanceof LockState.Remote).count();
    }

    public long barrierCount() {
        return readings.stream().filter(r -> r.details() instanceof LockState.Barrier).count();
    }

    public long safeCount() {
        return readings.stream().filter(r -> r.details() instanceof LockState.Safe).count();
    }

    public long lockedCount() {
        return readings.stream().filter(r -> r.status() == StatusLock.LOCKED).count();
    }
}
