package notificationsystem;

import java.util.HashMap;
import java.util.Map;

public class NotificationService {
    private final Map<ChannelType,NotificationChannel> channels;
    public NotificationService(Map<ChannelType,NotificationChannel> channels)
    {
        this.channels = new HashMap<>(channels);
    }
    public void notify(User user, Notification notification)
    {
        if(user==null) throw new IllegalArgumentException("User object cannot be Null");
        if(notification==null) throw new IllegalArgumentException("Notification object cannot be Null");
        for(ChannelType channelType:user.getChannels())
        {
            NotificationChannel notificationChannel = channels.get(channelType);
            if(notificationChannel == null)
            {
                System.out.println("No channel registered for "+channelType);
                continue;
            }
            try {
                notificationChannel.send(user,notification);
            }
            catch (Exception e)
            {
                System.out.println("Not able to Send notification to " + channelType );
                System.out.println("Full Error:" + e.getMessage() );
            }
        }

    }
}
