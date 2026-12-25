package notificationsystem;

public class SMSChannel implements NotificationChannel{
    @Override
    public void send(User user, Notification notification) {
        System.out.println("SMS Notification Sent for " + user.getName() + " to their PhoneNo "+ user.getPhoneNumber());
        System.out.println();
        System.out.println("Body:" + notification.getMessage());
    }

}
