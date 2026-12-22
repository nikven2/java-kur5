package remotelock.server;

import java.io.IOException;
import java.net.*;
import remotelock.protocol.*;

public final class StatisticsPublisher implements AutoCloseable {
    private final DatagramSocket socket;
    private final InetAddress destination;
    private final int port;
    private long sequence = System.currentTimeMillis();

    public StatisticsPublisher(NetworkConfig config) throws IOException {
        destination = InetAddress.getByName(config.statisticsHost());
        // MTU calculations are for IPv4.
        if (!(destination instanceof Inet4Address) || destination.isMulticastAddress()) {
            throw new IllegalArgumentException("Для статистики укажите IPv4 unicast/broadcast");
        }
        port = config.statisticsPort();
        socket = new DatagramSocket();
        socket.setBroadcast(true);
    }

    public void publish(Statistics statistics) throws IOException {
        for (byte[] bytes : StatisticsPackets.pack(++sequence, statistics)) {
            socket.send(new DatagramPacket(bytes, bytes.length, destination, port));
        }
    }

    @Override
    public void close() {
        socket.close();
    }
}
