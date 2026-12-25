package logger;

import java.time.LocalDateTime;

public class JsonFormatter implements LogFormatter{
    @Override
    public String format(LogLevel logLevel, String message)
    {
        return "{\"time\":\"" + LocalDateTime.now() + "\","
                + "\"level\":\"" + logLevel + "\","
                + "\"message\":\"" + message + "\"}";
    }
}
