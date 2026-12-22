package remotelock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;

import remotelock.client.LockClient;
import remotelock.client.StatisticsReceiver;
import remotelock.protocol.*;

public final class StatisticsTest {
    public static void main(String[] args) throws Exception {
        NetworkConfig config = NetworkConfig.load();
        LockClient client = new LockClient(config);
        List<LockState> locks = ok(client, Request.of(Command.LIST, null)).locks();
        check(locks.size() == 3, "Initial catalog");

        // A UDP message is sent periodically without any request.
        try (StatisticsReceiver receiver = new StatisticsReceiver(config)) {
            long deadline = System.currentTimeMillis() + 5000;
            while (receiver.latest() == null && System.currentTimeMillis() < deadline) Thread.sleep(25);
            Statistics before = receiver.latest();
            check(before != null && before.remoteCount() == 1 && before.barrierCount() == 1 &&
                    before.safeCount() == 1, "Unsolicited statistics and counts");
            boolean changed = false;
            while (System.currentTimeMillis() < deadline) {
                Thread.sleep(50);
                Statistics after = receiver.latest();
                if (after.timestamp() > before.timestamp() && !after.readings().equals(before.readings())) {
                    changed = true;
                    break;
                }
            }
            check(changed, "Random fields refreshed in background");
        }

        // If the file changes on disk, the running catalog is not automatically reread.
        Path file = config.dataFile();
        String originalFile = Files.readString(file);
        Files.writeString(file, "");
        check(ok(client, Request.of(Command.LIST, null)).locks().size() == 3, "Read only at startup");
        Files.writeString(file, originalFile);

        // A real LIST response larger than TCP MSS, not merely an in-memory codec test.
        StringBuilder largeFile = new StringBuilder();
        for (int i = 0; i < 30; i++) {
            largeFile.append(originalFile);
            largeFile.append(System.lineSeparator());
        }
        // Each of the three object IDs must be unique.
        String unique = java.util.regex.Pattern.compile("(?m)^id: [^,]+,")
                .matcher(largeFile).replaceAll(match -> "id: " + UUID.randomUUID() + ",");
        Files.writeString(file.getParent().resolve("large.txt"), unique);
        ok(client, Request.of(Command.RELOAD, null, "large.txt"));
        Response large = ok(client, Request.of(Command.LIST, null));
        check(large.locks().size() == 90 && Wire.encodeResponse(large).length > Wire.TCP_CHUNK * 2,
                "Large catalog over real TCP");
        ok(client, Request.of(Command.RELOAD, null, file.getFileName().toString()));

        // Commands, persistent UUID, concurrent clients and CSV monitoring.
        UUID export = UUID.fromString(ok(client, Request.of(Command.CSV_BEGIN, null, "monitor.csv")).message());
        LockState added = ok(client, Request.of(Command.ADD, null, "remote", "Тест", "Завод",
                "Модель", "Сталь", "LOCKED")).locks().getFirst();
        ok(client, Request.of(Command.RENAME, added.id(), "Новое название"));
        ok(client, Request.of(Command.REMOTE_CONTROL, added.id(), "true"));
        ok(client, Request.of(Command.AUTO_LOCK, added.id(), "true"));
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var requests = new ArrayList<java.util.concurrent.Future<Response>>();
            for (int i = 0; i < 20; i++) {
                requests.add(pool.submit(() -> client.request(Request.of(Command.GET, added.id()))));
            }
            for (var request : requests) check(request.get().success(), "Concurrent GET");
        }
        check(ok(client, Request.of(Command.GET, added.id())).locks().getFirst().name().equals("Новое название"),
                "Rename on server");
        check(ok(client, Request.of(Command.CSV_SAMPLE, export)).success(), "CSV sample");
        ok(client, Request.of(Command.CSV_END, export));
        check(Files.readString(file.getParent().resolve("monitor.csv")).contains("Новое название"),
                "CSV resides on server");
        ok(client, Request.of(Command.SAVE, null));
        ok(client, Request.of(Command.RELOAD, null));
        check(ok(client, Request.of(Command.GET, added.id())).locks().getFirst().name().equals("Новое название"),
                "Persistent properties and UUID");
        ok(client, Request.of(Command.DELETE, added.id()));
        check(!client.request(Request.of(Command.GET, added.id())).success(), "Delete by stable UUID");
        check(!client.request(Request.of(Command.SET_FILE, null, "../outside.txt")).success(), "Path restriction");

        // A failed safe operation mutates the server-side attempt counter.
        LockState safe = locks.stream().filter(s -> s.details() instanceof LockState.Safe).findFirst().orElseThrow();
        ok(client, Request.of(Command.ALARM, safe.id(), "false"));
        for (int i = 0; i < 3; i++) {
            check(!client.request(Request.of(Command.UNLOCK, safe.id(), safe.keyId().toString(), "wrong")).success(),
                    "Wrong safe code");
        }
        check(((LockState.Safe) ok(client, Request.of(Command.GET, safe.id())).locks().getFirst().details()).blocked(),
                "Safe blocked on server");
        ok(client, Request.of(Command.RESET_BLOCKING, safe.id(), "4321"));
        check(!((LockState.Safe) ok(client, Request.of(Command.GET, safe.id())).locks().getFirst().details()).blocked(),
                "Safe unblocked");

        // UDP fragmentation, reordering, duplication, loss and complete snapshots.
        List<LockState> many = new ArrayList<>();
        for (int i = 0; i < 100; i++) many.addAll(locks);
        Statistics original = Statistics.from(many);
        List<byte[]> packets = StatisticsPackets.pack(1, original);
        check(packets.size() > 2, "Fragmented UDP snapshot");
        check(packets.stream().allMatch(p -> p.length <= StatisticsPackets.DATAGRAM_SIZE), "MTU limit");
        var receiver = new StatisticsPackets.Receiver();
        check(receiver.accept(packets.getFirst(), packets.getFirst().length).isEmpty(), "Incomplete snapshot");
        check(receiver.accept(packets.getFirst(), packets.getFirst().length).isEmpty(), "Duplicate packet");
        List<byte[]> next = new ArrayList<>(StatisticsPackets.pack(2, original));
        Collections.reverse(next);
        Statistics rebuilt = null;
        for (byte[] part : next) {
            var result = receiver.accept(part, part.length);
            if (result.isPresent()) rebuilt = result.get();
        }
        check(original.equals(rebuilt), "Reassembled latest snapshot");
        check(receiver.accept(packets.getLast(), packets.getLast().length).isEmpty(), "Old packet ignored");
        System.out.println("StatisticsTest passed");
    }

    private static Response ok(LockClient client, Request request) throws Exception {
        Response response = client.request(request);
        check(response.success(), request.command() + ": " + response.message());
        return response;
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
