package logger;

public class Main {
    public static void main(String[] args) {
        Logger logger = Logger.getInstance();
        logger.addDestination(new ConsoleDestination());
        logger.setLogLevel(LogLevel.INFO);
        logger.setFormatter(new JsonFormatter());

        logger.debug("hidden");     // should NOT print
        logger.info("Server started");
        logger.error("Payment failed");

    }
}

