package remotelock.server;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import remotelock.protocol.*;

public final class ServerMain {
    private ServerMain() {
    }

    public static void main(String[] args) {
        try {
            NetworkConfig config = NetworkConfig.load();
            LockService service = new LockService(config.dataFile());
            try (StatisticsPublisher publisher = new StatisticsPublisher(config)) {
                var scheduler = Executors.newScheduledThreadPool(2);
                try {
                    scheduler.scheduleWithFixedDelay(() -> {
                        try {
                            service.refreshTelemetry();
                        } catch (RuntimeException e) {
                            System.err.println("Ошибка обновления: " + e.getMessage());
                        }
                    }, 0, config.updateMillis(), TimeUnit.MILLISECONDS);
                    scheduler.scheduleWithFixedDelay(() -> {
                        try {
                            publisher.publish(Statistics.from(service.states()));
                        } catch (IOException | RuntimeException e) {
                            System.err.println("Ошибка UDP: " + e.getMessage());
                        }
                    }, 0, config.statisticsMillis(), TimeUnit.MILLISECONDS);
                    new TcpServer(config, service).run();
                } finally {
                    scheduler.shutdownNow();
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Ошибка сервера: " + e.getMessage());
            System.exit(1);
        }
    }
}
