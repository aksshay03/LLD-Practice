package notificationsystem;

public interface NotificationChannel {
    void send(User user, Notification notification);
}
