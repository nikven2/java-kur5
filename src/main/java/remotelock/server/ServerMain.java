package remotelock.server;

import java.io.IOException;
import remotelock.protocol.NetworkConfig;

public final class ServerMain {
    private ServerMain() {
    }

    public static void main(String[] args) {
        try {
            NetworkConfig config = NetworkConfig.load();
            LockService service = new LockService(config.dataFile());
            new TcpServer(config, service).run();
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Ошибка сервера: " + e.getMessage());
            System.exit(1);
        }
    }
}
