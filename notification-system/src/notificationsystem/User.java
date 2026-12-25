package notificationsystem;

import java.util.*;

public class User {
    private final String userid;
    private final String name;
    private final String email;
    private final String phonenumber;
    private final Set<ChannelType> channels = new HashSet<>();

    public User(String name, String email, String phoneno) {
        this.userid = UUID.randomUUID().toString();
        if (name.isBlank() ) throw new IllegalArgumentException("Name cannot be Empty or Blank");
        if (email.isBlank() ) throw new IllegalArgumentException("email cannot be Empty or Blank");
        if (phoneno.isBlank())
            throw new IllegalArgumentException("phoneno cannot be Empty or Blank");
        this.name = name;
        this.email = email;
        this.phonenumber = phoneno;
    }

    public void setChannel(ChannelType channelType) {
        if (channelType == null)
            throw new IllegalArgumentException("Channel Type cannot be null");
        channels.add(channelType);
    }
    public Set<ChannelType> getChannels()
    {
        return Collections.unmodifiableSet( channels);
    }
    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
    public String getPhoneNumber() {
        return phonenumber;
    }

}
