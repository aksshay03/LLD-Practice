package logger;

public class FileDestination implements LogDestination {

    public LogLevel getMinLevel()
    {
        return LogLevel.DEBUG;
    }
    @Override
    public void write(String formattedMessage) {
        System.out.println("Writing in the File:" + formattedMessage);
    }
}
