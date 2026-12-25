package notificationsystem;

public class EmailChannel implements NotificationChannel{

    @Override
    public void send(User user, Notification notification)
    {
        System.out.println("Email Notification Sent for " + user.getName() + " to their MailId "+ user.getEmail());
        System.out.println();
        System.out.println("Body:" + notification.getMessage());
    }
}
