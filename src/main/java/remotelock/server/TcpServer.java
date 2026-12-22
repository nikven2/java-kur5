package remotelock.server;

import java.io.IOException;
import java.net.*;
import remotelock.protocol.*;

public final class TcpServer {
    private final NetworkConfig config;
    private final LockService service;

    public TcpServer(NetworkConfig config, LockService service) {
        this.config = config;
        this.service = service;
    }

    public void run() throws IOException {
        try (ServerSocket server = new ServerSocket()) {
            server.bind(new InetSocketAddress(config.bindHost(), config.serverPort()));
            System.out.printf("TCP: %s:%d%n", config.bindHost(), config.serverPort());
            while (!Thread.currentThread().isInterrupted()) {
                handle(server.accept());
            }
        }
    }

    private void handle(Socket socket) {
        try (socket) {
            socket.setSoTimeout(config.timeoutMillis());
            Response response;
            try {
                Request request = Wire.decodeRequest(Wire.readFrame(socket.getInputStream()));
                response = service.handle(request);
            } catch (IOException e) {
                response = Response.error("Некорректный запрос");
            }
            Wire.writeFrame(socket.getOutputStream(), Wire.encodeResponse(response));
        } catch (IOException e) {
            System.err.println("Ошибка соединения: " + e.getMessage());
        }
    }
}
