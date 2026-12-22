package remotelock.protocol;

import java.util.List;
import java.util.UUID;

public record Request(Command command, UUID lockId, List<String> arguments) {
    public Request {
        arguments = List.copyOf(arguments);
    }

    public static Request of(Command command, UUID lockId, String... arguments) {
        return new Request(command, lockId, List.of(arguments));
    }
}
