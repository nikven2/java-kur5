package remotelock.client;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import remotelock.protocol.*;

public final class LockClient {
    private final NetworkConfig config;

    public LockClient(NetworkConfig config) {
        this.config = config;
    }

    public Response request(Request request) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(config.serverHost(), config.serverPort()),
                    config.timeoutMillis());
            socket.setSoTimeout(config.timeoutMillis());
            Wire.writeFrame(socket.getOutputStream(), Wire.encodeRequest(request));
            return Wire.decodeResponse(Wire.readFrame(socket.getInputStream()));
        }
    }
}
