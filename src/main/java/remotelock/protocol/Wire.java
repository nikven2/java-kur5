package remotelock.protocol;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import remotelock.lock.StatusLock;

/**
 * Binary protocol: a four-byte length followed by a versioned message.
 * TCP is a byte stream; a frame may span multiple TCP segments.
 */
public final class Wire {
    public static final int MAX_FRAME = 4 * 1024 * 1024;
    public static final int TCP_CHUNK = 1500 - 20 - 20;
    private static final int VERSION = 1;

    private Wire() {
    }

    public static void writeFrame(OutputStream out, byte[] payload) throws IOException {
        checkLength(payload.length);
        ByteArrayOutputStream frame = new ByteArrayOutputStream(payload.length + 4);
        DataOutputStream data = new DataOutputStream(frame);
        data.writeInt(payload.length);
        data.write(payload);
        byte[] bytes = frame.toByteArray();
        for (int offset = 0; offset < bytes.length; offset += TCP_CHUNK) {
            out.write(bytes, offset, Math.min(TCP_CHUNK, bytes.length - offset));
        }
        out.flush();
    }

    public static byte[] readFrame(InputStream in) throws IOException {
        DataInputStream data = new DataInputStream(in);
        int length = data.readInt();
        checkLength(length);
        byte[] bytes = new byte[length];
        data.readFully(bytes);
        return bytes;
    }

    public static byte[] encodeRequest(Request request) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION);
            out.writeByte(request.command().ordinal());
            out.writeBoolean(request.lockId() != null);
            if (request.lockId() != null) {
                writeUuid(out, request.lockId());
            }
            if (request.arguments().size() > 16) {
                throw new IOException("Слишком много аргументов");
            }
            out.writeByte(request.arguments().size());
            for (String arg : request.arguments()) {
                out.writeUTF(arg);
            }
        }
        return bytes.toByteArray();
    }

    public static Request decodeRequest(byte[] payload) throws IOException {
        try (DataInputStream in = input(payload)) {
            Command command = readEnum(in, Command.values());
            UUID id = in.readBoolean() ? readUuid(in) : null;
            int count = in.readUnsignedByte();
            if (count > 16) {
                throw new IOException("Слишком много аргументов");
            }
            List<String> arguments = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                arguments.add(in.readUTF());
            }
            requireEnd(in);
            return new Request(command, id, arguments);
        }
    }

    public static byte[] encodeResponse(Response response) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION);
            out.writeBoolean(response.success());
            out.writeUTF(response.message());
            out.writeInt(response.locks().size());
            for (LockState lock : response.locks()) {
                writeLock(out, lock);
            }
        }
        byte[] payload = bytes.toByteArray();
        checkLength(payload.length);
        return payload;
    }

    public static Response decodeResponse(byte[] payload) throws IOException {
        try (DataInputStream in = input(payload)) {
            boolean success = in.readBoolean();
            String message = in.readUTF();
            int count = in.readInt();
            if (count < 0 || count > payload.length / 40) {
                throw new IOException("Некорректное количество объектов");
            }
            List<LockState> locks = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                locks.add(readLock(in));
            }
            requireEnd(in);
            return new Response(success, message, locks);
        }
    }

    private static void writeLock(DataOutputStream out, LockState lock) throws IOException {
        writeUuid(out, lock.id());
        out.writeUTF(lock.name());
        out.writeUTF(lock.manufacturer());
        out.writeUTF(lock.model());
        out.writeUTF(lock.material());
        writeUuid(out, lock.keyId());
        out.writeUTF(lock.keyName());
        out.writeByte(lock.status().ordinal());
        writeDetails(out, lock.details());
    }

    private static void writeDetails(DataOutputStream out, LockState.Details details) throws IOException {
        switch (details) {
            case LockState.Remote remote -> {
                out.writeByte(0);
                out.writeBoolean(remote.remoteControl());
                out.writeBoolean(remote.autoLock());
                out.writeInt(remote.battery());
                out.writeInt(remote.signal());
                out.writeInt(remote.operations());
            }
            case LockState.Barrier barrier -> {
                out.writeByte(1);
                out.writeBoolean(barrier.automaticMode());
                out.writeBoolean(barrier.vehicle());
                out.writeBoolean(barrier.obstacle());
                out.writeInt(barrier.temperature());
                out.writeInt(barrier.passages());
            }
            case LockState.Safe safe -> {
                out.writeByte(2);
                out.writeBoolean(safe.alarm());
                out.writeBoolean(safe.blocked());
                out.writeInt(safe.attempts());
                out.writeInt(safe.vibration());
            }
        }
    }

    private static LockState readLock(DataInputStream in) throws IOException {
        UUID id = readUuid(in);
        String name = in.readUTF();
        String manufacturer = in.readUTF();
        String model = in.readUTF();
        String material = in.readUTF();
        UUID keyId = readUuid(in);
        String keyName = in.readUTF();
        StatusLock status = readEnum(in, StatusLock.values());
        LockState.Details details = readDetails(in);
        return new LockState(id, name, manufacturer, model, material, keyId, keyName, status, details);
    }

    private static LockState.Details readDetails(DataInputStream in) throws IOException {
        return switch (in.readUnsignedByte()) {
            case 0 -> new LockState.Remote(in.readBoolean(), in.readBoolean(),
                    in.readInt(), in.readInt(), in.readInt());
            case 1 -> new LockState.Barrier(in.readBoolean(), in.readBoolean(),
                    in.readBoolean(), in.readInt(), in.readInt());
            case 2 -> new LockState.Safe(in.readBoolean(), in.readBoolean(),
                    in.readInt(), in.readInt());
            default -> throw new IOException("Неизвестный тип замка");
        };
    }

    public static byte[] encodeStatistics(Statistics statistics) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION);
            out.writeLong(statistics.timestamp());
            out.writeInt(statistics.readings().size());
            for (Statistics.Reading reading : statistics.readings()) {
                writeUuid(out, reading.id());
                out.writeUTF(reading.name());
                out.writeByte(reading.status().ordinal());
                writeDetails(out, reading.details());
            }
        }
        byte[] payload = bytes.toByteArray();
        checkLength(payload.length);
        return payload;
    }

    public static Statistics decodeStatistics(byte[] payload) throws IOException {
        try (DataInputStream in = input(payload)) {
            long timestamp = in.readLong();
            int count = in.readInt();
            if (count < 0 || count > payload.length / 28) {
                throw new IOException("Некорректное количество показаний");
            }
            List<Statistics.Reading> readings = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                readings.add(new Statistics.Reading(readUuid(in), in.readUTF(),
                        readEnum(in, StatusLock.values()), readDetails(in)));
            }
            requireEnd(in);
            return new Statistics(timestamp, readings);
        }
    }

    private static DataInputStream input(byte[] payload) throws IOException {
        checkLength(payload.length);
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload));
        if (in.readUnsignedByte() != VERSION) {
            throw new IOException("Неизвестная версия протокола");
        }
        return in;
    }

    private static void checkLength(int length) throws IOException {
        if (length <= 0 || length > MAX_FRAME) {
            throw new IOException("Недопустимый размер сообщения: " + length);
        }
    }

    private static void requireEnd(DataInputStream in) throws IOException {
        if (in.read() != -1) {
            throw new IOException("Лишние данные в сообщении");
        }
    }

    private static <E> E readEnum(DataInputStream in, E[] values) throws IOException {
        int index = in.readUnsignedByte();
        if (index >= values.length) {
            throw new IOException("Неизвестное значение перечисления");
        }
        return values[index];
    }

    private static void writeUuid(DataOutputStream out, UUID id) throws IOException {
        out.writeLong(id.getMostSignificantBits());
        out.writeLong(id.getLeastSignificantBits());
    }

    private static UUID readUuid(DataInputStream in) throws IOException {
        return new UUID(in.readLong(), in.readLong());
    }
}
