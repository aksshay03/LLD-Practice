# Logger (Low Level Design)

## 1. Problem statement
Design a logging library that application code can call from anywhere (`logger.info("...")`).

### Requirements
- One shared logger for the whole application.
- Levels: DEBUG < INFO < WARN < ERROR.
- A global minimum level: messages below it are dropped.
- Multiple destinations (console, file, ...). Each destination has its own minimum level.
- Pluggable output format (plain text, JSON, ...).
- Safe to use from many threads.

### Out of scope (possible extensions)
Async logging, log rotation, structured fields/MDC, real file I/O.

## 2. Entities
| Entity | Kind | Why |
|---|---|---|
| `Logger` | class (Singleton) | single entry point, owns config |
| `LogLevel` | enum | fixed set of ordered values |
| `LogDestination` | interface | where a line is written; many implementations |
| `ConsoleDestination`, `FileDestination` | classes | concrete destinations |
| `LogFormatter` | interface | how a line looks; many implementations |
| `PlainTextFormatter`, `JsonFormatter` | classes | concrete formats |

## 3. Class diagram
```mermaid
classDiagram
    class Logger {
        -static volatile Logger instance
        -volatile LogLevel minLevel
        -volatile LogFormatter logFormatter
        -List~LogDestination~ destinationList
        +getInstance() Logger
        +addDestination(LogDestination)
        +setLogLevel(LogLevel)
        +setFormatter(LogFormatter)
        +debug(String)
        +info(String)
        +warn(String)
        +error(String)
        -log(LogLevel, String)
    }
    class LogLevel {
        <<enumeration>>
        DEBUG
        INFO
        WARN
        ERROR
    }
    class LogDestination {
        <<interface>>
        +getMinLevel() LogLevel
        +write(String)
    }
    class LogFormatter {
        <<interface>>
        +format(LogLevel, String) String
    }
    LogDestination <|.. ConsoleDestination
    LogDestination <|.. FileDestination
    LogFormatter <|.. PlainTextFormatter
    LogFormatter <|.. JsonFormatter
    Logger o-- LogDestination
    Logger o-- LogFormatter
    Logger --> LogLevel
```

## 4. Sequence diagram: `logger.info("Server started")`
```mermaid
sequenceDiagram
    participant App
    participant Logger
    participant Formatter as LogFormatter
    participant Dest as LogDestination
    App->>Logger: info("Server started")
    Logger->>Logger: log(INFO, msg)
    alt INFO < global minLevel
        Logger-->>App: dropped
    else passes global level
        Logger->>Formatter: format(INFO, msg)
        Formatter-->>Logger: formatted line
        loop each destination
            alt INFO >= dest.getMinLevel()
                Logger->>Dest: write(line)
            end
        end
    end
```

## 5. Design choices, patterns and principles
**Singleton (Logger).** The whole app must share one configuration, so there is one instance, created lazily with double-checked locking and a `volatile` field.

**Strategy (LogFormatter, LogDestination).** Behaviour that varies (format, output target) sits behind an interface and is plugged into `Logger`. Adding JSON output or a database destination means adding a class, not editing `Logger`.

**SOLID**
- **S**: `Logger` filters and dispatches. Formatting and writing live in other classes.
- **O**: new formats and destinations are added without changing `Logger`.
- **L**: any `LogFormatter` or `LogDestination` can replace another without breaking `Logger`.
- **I**: both interfaces are small and focused.
- **D**: `Logger` depends on the interfaces, not on `ConsoleDestination` or `PlainTextFormatter`.

## 6. Thread safety
| Item | Technique | Why |
|---|---|---|
| `instance` | `volatile` + double-checked locking | stops another thread seeing a half-built object (constructor/assignment reordering) |
| `minLevel`, `logFormatter` | `volatile` | one thread's write must be visible to others; a single write needs no lock |
| `destinationList` | `CopyOnWriteArrayList` | iteration in `log()` works on a snapshot, so adds never cause `ConcurrentModificationException`; reads are frequent, writes rare |

`volatile` fixes visibility only. Compound actions such as `count++` still need a lock or an `Atomic*` class.

## 7. Common bug found while building this
Per-destination filtering must compare the message's level, not the global level:
```java
if (logLevel.ordinal() >= d.getMinLevel().ordinal()) {
    d.write(formattedMessage);
}
```

## 8. Follow-up interview questions
1. **Add a new format (e.g. XML)?** Implement `LogFormatter`; `Logger` is unchanged (Open/Closed).
2. **Different level per destination?** Store the level on the destination (done here), or wrap each destination in a filter.
3. **Why Singleton, and how do you test it?** One shared config is the benefit. The cost is global state and a private constructor, which is hard to mock. Alternative: create one instance and inject it via dependency injection.
4. **Why `volatile` on the singleton?** Prevents publishing a partially constructed object.
5. **Why `CopyOnWriteArrayList`, and when would you not use it?** Great for read-heavy, write-rare lists. Avoid it when the list changes often, since each write copies the array.
6. **File writes are slow. What now?** Async logging: `log()` puts the line on a `BlockingQueue` and a worker thread writes it. Discuss queue size, drop vs block when full, and flushing on shutdown.
7. **Two threads write to the same file?** Make `write()` synchronized, or let a single writer thread own the file.
8. **Log rotation?** A rolling file destination that switches files by size or date.
9. **JSON message contains a quote?** Escape special characters, or use a JSON library.
10. **Add a `FATAL` level?** Add it to the enum. Ordering-based filtering keeps working.
11. **Add context such as request id or thread name?** Pass extra fields to the formatter, or use a thread-local context (MDC).
12. **Change the level at runtime?** Already possible, because `minLevel` is volatile.

## 9. Run it
```java
Logger logger = Logger.getInstance();
logger.addDestination(new ConsoleDestination());
logger.setLogLevel(LogLevel.INFO);
logger.setFormatter(new JsonFormatter());

logger.debug("hidden");
logger.info("Server started");
logger.error("Payment failed");
```
