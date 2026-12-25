package logger;

public class ConsoleDestination implements LogDestination {

    @Override
    public LogLevel getMinLevel()
    {
        return LogLevel.INFO;
    }
    @Override
    public void write(String formattedMessage) {
        System.out.println("Writing in the Console:" + formattedMessage);
    }
}
