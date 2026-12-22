package remotelock;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import remotelock.client.LockClient;
import remotelock.protocol.*;

public final class NetworkTest {
    public static void main(String[] args) throws Exception {
        LockClient client = new LockClient(NetworkConfig.load());
        Response list = client.request(Request.of(Command.LIST, null));
        check(list.success() && list.locks().size() == 3, "Initial catalog");
        LockState lock = list.locks().stream()
                .filter(s -> s.details() instanceof LockState.Remote).findFirst().orElseThrow();
        Response unlock = client.request(Request.of(Command.UNLOCK, lock.id(), lock.keyId().toString()));
        check(unlock.success() && unlock.locks().getFirst().status().name().equals("UNLOCKED"), "Correct key");
        Response wrong = client.request(Request.of(Command.LOCK, lock.id(), UUID.randomUUID().toString()));
        check(!wrong.success(), "Unknown key");
        Response wrongExisting = client.request(Request.of(Command.LOCK, lock.id(),
                list.locks().stream().filter(s -> !s.id().equals(lock.id())).findFirst().orElseThrow().keyId().toString()));
        check(!wrongExisting.success(), "Wrong existing key");
        check(!client.request(Request.of(Command.GET, UUID.randomUUID())).success(), "Unknown lock");
        List<LockState> many = new ArrayList<>();
        for (int i = 0; i < 200; i++) many.addAll(list.locks());
        Response original = Response.ok("Большой снимок", many);
        byte[] payload = Wire.encodeResponse(original);
        check(payload.length > Wire.TCP_CHUNK * 2, "Multi-segment payload");
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        Wire.writeFrame(stream, payload);
        var input = new FilterInputStream(new ByteArrayInputStream(stream.toByteArray())) {
            @Override
            public int read(byte[] b, int off, int len) throws IOException {
                return super.read(b, off, Math.min(len, 7));
            }
        };
        check(Wire.decodeResponse(Wire.readFrame(input)).equals(original), "Partial reads");
        try {
            Wire.readFrame(new ByteArrayInputStream(new byte[]{127, 0, 0, 0}));
            throw new AssertionError("Oversized frame accepted");
        } catch (IOException expected) {
            // Expected.
        }
        check(client.request(Request.of(Command.LIST, null)).success(), "Server remains available");
        System.out.println("NetworkTest passed");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
