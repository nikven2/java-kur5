package remotelock.protocol;

import java.util.List;

public record Response(boolean success, String message, List<LockState> locks) {
    public Response {
        locks = List.copyOf(locks);
    }

    public static Response ok(String message, List<LockState> locks) {
        return new Response(true, message, locks);
    }

    public static Response error(String message) {
        return new Response(false, message, List.of());
    }
}
