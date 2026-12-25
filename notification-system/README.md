# Notification System (Low Level Design)

## 1. Problem statement
Design a service that sends a notification to a user through the delivery channels (Email, SMS, Push) that the user has chosen.

### Requirements
- Send a notification to one user, on every channel that user accepts.
- A user can accept several channels (Email + SMS, Push only, ...).
- A notification has a type (OTP, ORDER, UPDATE, PROMOTION) and a message.
- Adding a new channel (e.g. WhatsApp) must not change existing code.
- If one channel fails, the other channels still send.

### Clarification: what "channel" means here
A channel is a **delivery route** (email, SMS, push). The system targets **one user** and sends on all that user's channels.
The other reading, "users subscribe to a topic and one message goes to all subscribers", is **Publish-Subscribe / Observer**. That is a different problem and not covered here.

### Out of scope (extensions)
Retries, queues, templates, scheduling, per-type preferences, real providers.

## 2. Entities
| Entity | Kind | Why |
|---|---|---|
| `ChannelType` | enum | fixed set: EMAIL, SMS, PUSH |
| `NotificationType` | enum | fixed set: OTP, ORDER, UPDATE, PROMOTION |
| `User` | class | id, name, email, phone, accepted channels |
| `Notification` | class (immutable) | type + message |
| `NotificationChannel` | interface | `send(User, Notification)` |
| `EmailChannel`, `SMSChannel`, `PushChannel` | classes | concrete channels |
| `NotificationService` | class | entry point, `notify(user, notification)` |

## 3. Class diagram
```mermaid
classDiagram
    class NotificationService {
        -Map~ChannelType, NotificationChannel~ channels
        +NotificationService(Map)
        +notify(User, Notification)
    }
    class NotificationChannel {
        <<interface>>
        +send(User, Notification)
    }
    class User {
        -String userid
        -String name
        -String email
        -String phonenumber
        -Set~ChannelType~ channels
        +setChannel(ChannelType)
        +getChannels() Set~ChannelType~
    }
    class Notification {
        -NotificationType notificationType
        -String message
        +getMessage() String
        +getNotificationType() NotificationType
    }
    class ChannelType {
        <<enumeration>>
        EMAIL
        SMS
        PUSH
    }
    class NotificationType {
        <<enumeration>>
        OTP
        ORDER
        UPDATE
        PROMOTION
    }
    NotificationChannel <|.. EmailChannel
    NotificationChannel <|.. SMSChannel
    NotificationChannel <|.. PushChannel
    NotificationService o-- NotificationChannel
    NotificationService ..> User
    NotificationService ..> Notification
    User --> ChannelType
    Notification --> NotificationType
```

## 4. Sequence diagram: `notify(user, notification)`
```mermaid
sequenceDiagram
    participant App
    participant Service as NotificationService
    participant Map as channels map
    participant Ch as NotificationChannel
    App->>Service: notify(user, notification)
    Service->>Service: validate user and notification
    loop each ChannelType in user.getChannels()
        Service->>Map: get(channelType)
        alt no channel registered
            Service->>Service: print "No channel registered", continue
        else channel found
            Service->>Ch: send(user, notification)
            alt send throws
                Service->>Service: catch, print error, continue
            end
        end
    end
```

## 5. Design choices, patterns and principles
**Strategy.** Each channel is one implementation of `NotificationChannel`. The service depends only on the interface.

**Map lookup instead of if/else.** `Map<ChannelType, NotificationChannel>` replaces a chain of `if (type == EMAIL) ...`. Adding a channel is one new class plus one `put`.

**Dependency injection.** The map is passed through the constructor. There is no Singleton and no hidden global state, so the service is easy to test with fake channels.

**SOLID**
- **S**: the service routes, each channel delivers, `Notification` only holds data.
- **O**: new channels need no change in `NotificationService`.
- **L**: any `NotificationChannel` can replace another.
- **I**: the interface has one method.
- **D**: the service depends on the interface, not on `EmailChannel`.

**Defensive design**
- Fields are `final`. `Notification` is immutable, with validation in the constructor.
- `getChannels()` returns an unmodifiable view, so callers cannot change a user's channels.
- The service copies the map it receives (`new HashMap<>(channels)`).
- No per-call state is kept in fields. `user` and `notification` are method parameters only, so concurrent calls cannot overwrite each other.
- Each `send` is wrapped in `try/catch`, so one failing channel does not block the rest.
- A missing channel is checked explicitly instead of failing with a `NullPointerException`.

## 6. Thread safety
- `NotificationService` holds only a final, never-modified map, so `notify` can be called from many threads.
- `User.channels` is a plain `HashSet`. This is fine if users are set up once. If preferences change at runtime from another thread, use `ConcurrentHashMap.newKeySet()` or `CopyOnWriteArraySet`.

## 7. Mistakes found while building this
1. Storing `user` and `notification` as service fields (shared state, overwritten by concurrent calls).
2. A raw `HashSet` getter that leaked the internal set.
3. `map.get()` returning `null` for an unregistered channel, which was hidden by a catch-all.
4. `Notification` with setters and no constructor, so objects could be half-built.
5. `isBlank()` called on a `null` string, which throws `NullPointerException`.

## 8. Follow-up interview questions
1. **Add WhatsApp?** New class implementing `NotificationChannel`, one `put` in the map. No other change.
2. **One slow channel delays the others?** Send asynchronously: submit each `send` to an `ExecutorService`, or put messages on a queue with worker threads.
3. **Retry on failure?** Retry decorator or retry count with backoff; after the limit, move the message to a dead-letter store.
4. **Per notification type preferences (OTP always, promotions only by email)?** Make the user preference `Map<NotificationType, Set<ChannelType>>`.
5. **Message templates ("Hi {name}, your OTP is {otp}")?** Add a `TemplateEngine` or `MessageBuilder`; keep the channel unaware.
6. **Rate limiting (max 3 promotions per day)?** Add a rate limiter before sending, keyed by user and type.
7. **Priority (OTP before promotion)?** A priority queue in front of the sender.
8. **Broadcast to all users or a topic?** Loop over users, or use Pub-Sub / Observer for topic subscriptions.
9. **Avoid duplicate sends?** Give each notification an id and keep a "sent" store (idempotency).
10. **Why `EnumMap` instead of `HashMap`?** Keys are an enum, and `EnumMap` is faster and smaller. Mention it as a micro-optimisation.
11. **Why inject the map instead of a Singleton?** Easier to test (fake channels) and no global state.
12. **Delivery tracking (sent, failed, read)?** Make `send` return a result object and store a status per attempt.

## 9. Run it
```java
Map<ChannelType, NotificationChannel> channels = new HashMap<>();
channels.put(ChannelType.EMAIL, new EmailChannel());
channels.put(ChannelType.SMS, new SMSChannel());
channels.put(ChannelType.PUSH, new PushChannel());

NotificationService service = new NotificationService(channels);

User user = new User("Aksshay", "aksshay@example.com", "9000000000");
user.setChannel(ChannelType.EMAIL);
user.setChannel(ChannelType.SMS);

service.notify(user, new Notification("Your One Time Password is 1234", NotificationType.OTP));
```
