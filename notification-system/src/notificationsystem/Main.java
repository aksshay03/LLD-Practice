package notificationsystem;

import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args)
    {
        User user1 = new User("Aksshay","aksshaykumar1998@gmail.com","9023318655");
        User user2 = new User("Nitya","Nitya@gmail.com","34241234213");
        user1.setChannel(ChannelType.EMAIL);
        user2.setChannel(ChannelType.SMS);
        Notification notification1 = new Notification("Your One Time Password is 1234", NotificationType.OTP);
        Notification notification2 = new Notification("You have Loan offer for 25Lakhs", NotificationType.PROMOTION);

        Map<ChannelType,NotificationChannel> channels =  new HashMap<>();
        channels.put(ChannelType.EMAIL,new EmailChannel());
        channels.put(ChannelType.SMS,new SMSChannel());
        channels.put(ChannelType.PUSH,new PushChannel());

        NotificationService notificationService = new NotificationService(channels);
        notificationService.notify(user1,notification1);
        notificationService.notify(user2,notification2);
    }
}
