package remotelock.logger;

public interface Logger {
    void info(Object... info);

    void error(Object... info);
}
