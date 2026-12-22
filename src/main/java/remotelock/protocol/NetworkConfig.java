package remotelock.protocol;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class NetworkConfig {
    private final Properties properties;

    private NetworkConfig(Properties properties) {
        this.properties = properties;
    }

    public static NetworkConfig load() throws IOException {
        Path path = Path.of(System.getProperty("remotelock.config", "application.properties"));
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(path)) {
            properties.load(reader);
        }
        return new NetworkConfig(properties);
    }

    public String serverHost() {
        return required("server.host");
    }

    public String bindHost() {
        return required("server.bind");
    }

    public int serverPort() {
        return number("server.port", 1, 65535);
    }

    public int timeoutMillis() {
        return number("network.timeout.ms", 1, 120_000);
    }

    public Path dataFile() {
        return Path.of(required("server.data"));
    }

    private String required(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Не задана настройка " + key);
        }
        return value.trim();
    }

    private int number(String key, int min, int max) {
        int value = Integer.parseInt(required(key));
        if (value < min || value > max) {
            throw new IllegalArgumentException("Недопустимое значение " + key);
        }
        return value;
    }
}
