package remotelock.protocol;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Optional;

/** Fragment a full statistics snapshot into standard-MTU IPv4 UDP datagrams. */
public final class StatisticsPackets {
    public static final int DATAGRAM_SIZE = 1500 - 20 - 8;
    private static final int MAGIC = 0x524C5354;
    private static final int HEADER = 4 + 8 + 4 + 4;
    private static final int CHUNK = DATAGRAM_SIZE - HEADER;

    private StatisticsPackets() {
    }

    public static List<byte[]> pack(long sequence, Statistics statistics) throws IOException {
        byte[] payload = Wire.encodeStatistics(statistics);
        List<byte[]> packets = new ArrayList<>();
        for (int offset = 0; offset < payload.length; offset += CHUNK) {
            int length = Math.min(CHUNK, payload.length - offset);
            packets.add(ByteBuffer.allocate(HEADER + length)
                    .putInt(MAGIC).putLong(sequence).putInt(payload.length).putInt(offset)
                    .put(payload, offset, length).array());
        }
        return packets;
    }

    public static final class Receiver {
        private long sequence = Long.MIN_VALUE;
        private byte[] payload;
        private BitSet received;
        private boolean complete;

        public Optional<Statistics> accept(byte[] bytes, int length) throws IOException {
            if (length <= HEADER || length > DATAGRAM_SIZE || length > bytes.length) {
                throw new IOException("Неверная длина UDP-пакета");
            }
            ByteBuffer packet = ByteBuffer.wrap(bytes, 0, length);
            if (packet.getInt() != MAGIC) throw new IOException("Неверный тип UDP-пакета");
            long number = packet.getLong();
            int total = packet.getInt();
            int offset = packet.getInt();
            if (total <= 0 || total > Wire.MAX_FRAME || offset < 0 || offset >= total ||
                    offset % CHUNK != 0 || packet.remaining() != Math.min(CHUNK, total - offset)) {
                throw new IOException("Неверный фрагмент UDP");
            }
            if (number < sequence || (number == sequence && complete)) return Optional.empty();
            if (number > sequence) {
                sequence = number;
                payload = new byte[total];
                received = new BitSet();
                complete = false;
            }
            if (payload == null || payload.length != total) throw new IOException("Размер снимка изменился");
            packet.get(payload, offset, packet.remaining());
            received.set(offset / CHUNK);
            if (received.cardinality() == (total + CHUNK - 1) / CHUNK) {
                Statistics statistics = Wire.decodeStatistics(payload);
                complete = true;
                payload = null;
                return Optional.of(statistics);
            }
            return Optional.empty();
        }
    }
}
