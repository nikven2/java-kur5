package remotelock.client;

import java.io.IOException;
import java.net.*;
import java.util.concurrent.atomic.AtomicReference;
import remotelock.protocol.*;

public final class StatisticsReceiver implements AutoCloseable {
    private final DatagramSocket socket;
    private final InetAddress server;
    private final AtomicReference<Statistics> latest = new AtomicReference<>();
    private final Thread worker;

    public StatisticsReceiver(NetworkConfig config) throws IOException {
        server = InetAddress.getByName(config.serverHost());
        socket = new DatagramSocket(config.statisticsPort());
        worker = Thread.ofVirtual().name("statistics-receiver").start(this::receive);
    }

    public Statistics latest() {
        return latest.get();
    }

    private void receive() {
        byte[] bytes = new byte[StatisticsPackets.DATAGRAM_SIZE + 1];
        var assembler = new StatisticsPackets.Receiver();
        while (!socket.isClosed()) {
            try {
                DatagramPacket packet = new DatagramPacket(bytes, bytes.length);
                socket.receive(packet);
                if (!packet.getAddress().equals(server)) continue;
                assembler.accept(bytes, packet.getLength()).ifPresent(latest::set);
            } catch (IOException e) {
                if (!socket.isClosed()) System.err.println("UDP: " + e.getMessage());
            }
        }
    }

    @Override
    public void close() {
        socket.close();
    }
}
