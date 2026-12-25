package logger;

import java.time.LocalDateTime;

public class PlainTextFormatter implements LogFormatter{

    @Override
    public String format(LogLevel logLevel, String message)
    {
        return LocalDateTime.now() + " [ " + logLevel + " ] " + message;
    }
}
