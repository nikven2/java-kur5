package remotelock.lock.key;

import java.util.UUID;

public final class Key {
    private final UUID id;
    private final String name;

    Key(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    public UUID id() {
        return this.id;
    }

    public String name() {
        return this.name;
    }
}
