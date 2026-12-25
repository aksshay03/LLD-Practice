package logger;

public interface LogDestination {
    LogLevel getMinLevel();
    void write(String formattedMessage);
}
