package notificationsystem;

public class PushChannel implements NotificationChannel{
    @Override
    public void send(User user, Notification notification) {
        System.out.println("Push Notification Sent for " + user.getName() );
        System.out.println();
        System.out.println("Body:" + notification.getMessage());
    }
}
