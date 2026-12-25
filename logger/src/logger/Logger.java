package logger;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Logger {
    private static volatile Logger instance;
    private volatile LogLevel minLevel = LogLevel.INFO;
    private final List<LogDestination> destinationList = new CopyOnWriteArrayList<>();
    private volatile LogFormatter logFormatter = new PlainTextFormatter();

    private Logger() {

    }

    public static Logger getInstance() {
        if (instance == null) {
            synchronized (Logger.class) {
                if (instance == null) {
                    instance = new Logger();
                }
            }
        }
        return instance;
    }

    public void setFormatter(LogFormatter logFormatter)
    {
        if(logFormatter==null)
            throw new IllegalArgumentException("logFormatter Object cannot be null");
        this.logFormatter = logFormatter;
    }

    public void addDestination(LogDestination destination) {
        if (destination == null) {
            throw new IllegalArgumentException("LogDestination object cannot be null");
        }
        destinationList.add(destination);
    }

    public void setLogLevel(LogLevel logLevel) {
        if(logLevel == null)
            throw new IllegalArgumentException("LogLevel cannot be null");
        this.minLevel = logLevel;
    }

    private void log(LogLevel logLevel, String message) {
        if (logLevel.ordinal() < minLevel.ordinal()) return;
        String formattedMessage = logFormatter.format(logLevel, message);
        for (LogDestination d : destinationList) {
            if(logLevel.ordinal()>=d.getMinLevel().ordinal())
                d.write(formattedMessage);
        }
    }

    public void debug(String message) {
        log(LogLevel.DEBUG, message);
    }

    public void info(String message) {
        log(LogLevel.INFO, message);
    }

    public void warn(String message) {
        log(LogLevel.WARN, message);
    }

    public void error(String message) {
        log(LogLevel.ERROR, message);
    }
}
