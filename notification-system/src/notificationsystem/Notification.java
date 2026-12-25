package notificationsystem;

public class Notification {

    private final NotificationType notificationType;
    private final String message;

    public Notification(String message, NotificationType notificationType) {
        if (message == null || message.isBlank()) throw new IllegalArgumentException("Message cannot be null or Empty");
        if (notificationType == null) throw new IllegalArgumentException("Notification Type cannot be null");
        this.message = message;
        this.notificationType = notificationType;
    }

    public String getMessage() {
        return message;
    }

    public NotificationType getNotificationType() {
        return notificationType;
    }
}
