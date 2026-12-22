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

    public String statisticsHost() {
        return required("statistics.host");
    }

    public int statisticsPort() {
        return number("statistics.port", 1, 65535);
    }

    public int updateMillis() {
        return number("server.update.ms", 100, 3_600_000);
    }

    public int statisticsMillis() {
        return number("statistics.period.ms", 100, 3_600_000);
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
