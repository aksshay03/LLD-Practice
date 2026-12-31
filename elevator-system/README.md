# Elevator System (Low Level Design)

## 1. Problem statement
Design a building with several elevator cars. People press a hall button (floor + direction), the system picks a car, and the car serves its stops.

### Requirements
- Several cars, floors from -2 to 9.
- A hall request has a floor and a direction (UP or DOWN).
- The system picks the best car using a pluggable strategy.
- A car holds sorted stops and serves them in its current direction, then reverses (LOOK).
- Car capacity: boarding is refused when over capacity.
- If no car can take a request, it waits in a FIFO queue and is served when a car is free.

### Out of scope (possible extensions)
Threads per car, internal buttons by passengers, emergency stop, maintenance mode, priority floors, real timing of door and movement.

## 2. Entities
| Entity | Kind | Why |
|---|---|---|
| `ElevatorSystem` | class | entry point, dispatches requests, owns pending queue |
| `ElevatorCar` | class | holds floor, state, passengers, stops, and serves them |
| `ExternalRequest` | class | a hall call: floor and direction |
| `Direction` | enum | UP, DOWN, IDLE: fixed set |
| `State` | enum | IDLE, MOVING, DOOR_OPEN, DOOR_CLOSED: fixed set |
| `SchedulingStrategy` | interface | how a car is chosen; many rules possible |
| `NearestCarStrategy` | class | picks the closest idle car |

## 3. Class diagram
```mermaid
classDiagram
    class ElevatorSystem {
        -List~ElevatorCar~ elevatorList
        -SchedulingStrategy strategy
        -Queue~ExternalRequest~ pendingRequest
        +requestCar(ExternalRequest) ElevatorCar
        +processPendingRequest() ElevatorCar
        +getPendingCount() int
    }
    class ElevatorCar {
        -String elevatorId
        -int currentFloor
        -Direction direction
        -State state
        -int totalPassengers
        -TreeSet~Integer~ upStops
        -TreeSet~Integer~ downStops
        +addStops(int)
        +processStops()
        +moveUp(int)
        +moveDown(int)
        +boardPassengers(int)
        +leavePassengers(int)
    }
    class ExternalRequest {
        -int floor
        -Direction direction
    }
    class SchedulingStrategy {
        <<interface>>
        +selectCar(List~ElevatorCar~, ExternalRequest) ElevatorCar
    }
    class NearestCarStrategy
    class Direction {
        <<enumeration>>
        UP
        DOWN
        IDLE
    }
    class State {
        <<enumeration>>
        IDLE
        MOVING
        DOOR_OPEN
        DOOR_CLOSED
    }
    ElevatorSystem o-- ElevatorCar
    ElevatorSystem --> SchedulingStrategy
    ElevatorSystem o-- ExternalRequest
    SchedulingStrategy <|.. NearestCarStrategy
    ElevatorCar --> Direction
    ElevatorCar --> State
```

## 4. Sequence diagram (hall request)
```mermaid
sequenceDiagram
    participant U as User
    participant S as ElevatorSystem
    participant G as SchedulingStrategy
    participant C as ElevatorCar
    U->>S: requestCar(floor 5, UP)
    S->>G: selectCar(cars, request)
    alt a car is available
        G-->>S: car
        S->>C: addStops(5)
        S->>C: processStops()
        C-->>S: done (car IDLE again)
        S-->>U: car
    else no car available
        G-->>S: null
        S->>S: pendingRequest.add(request)
        S-->>U: null
    end
    Note over S,C: Later, processPendingRequest() peeks the oldest request,<br/>asks the strategy, and polls it only if a car accepted it.
```

## 5. Design choices, patterns and SOLID
- **Strategy:** `SchedulingStrategy` lets us swap the car-choosing rule (nearest, farthest, least loaded) without touching `ElevatorSystem` (Open/Closed).
- **Enums for `Direction` and `State`:** fixed values. State pattern is the next step if behavior per state grows.
- **LOOK stops:** two `TreeSet`s. A stop goes to `upStops` if above the car, `downStops` if below. `ceiling` and `floor` find the next stop in the current direction. Sets ignore duplicates and stay sorted.
- **Reverse only when empty:** the car keeps its direction until nothing is left that way. This avoids wasted turns.
- **Capacity enforced at boarding,** so an overloaded car can never exist.
- **Pending queue (FIFO):** `peek`, ask the strategy, `poll` only after a car accepts.
- **Single Responsibility:** `ElevatorCar` holds state and runs its loop, which is two jobs. A per-car controller is the planned extraction.

## 6. Thread safety
Current code is single-threaded, because `processStops()` runs the whole trip before returning.

| Concern | Technique | Why |
|---|---|---|
| Two requests pick the same idle car | make "select and assign" atomic (`synchronized` or a lock in `ElevatorSystem`) | otherwise both see the car as idle |
| New stop while the car moves | `ConcurrentSkipListSet` for stops (sorted, thread-safe, has `ceiling`/`floor`) | system thread adds, car thread reads |
| Idle car must wake when a stop arrives | `wait()` / `notify()` or a `BlockingQueue` | avoids a busy loop |
| Pending queue shared | `ConcurrentLinkedQueue` or guard with the same lock | several threads add and drain |

## 7. Bugs found while building
1. Second request in `Main` reused the first request object.
2. Car stayed busy after a trip (state not reset to IDLE), so later requests got `null`.
3. `removeFirst()` removed the lowest stop, not the one served.
4. `ceiling` or `floor` returned `null` and was assigned to `int` (NullPointerException). The right action is to reverse, not throw.
5. Typo: null check used `ceiling` but the code used `floor` in the down branch.
6. Direction reset to IDLE by `closeDoor()` could cause an infinite loop when both sets had stops.
7. Stops were filed by button direction, not by position relative to the car.
8. "Both empty, set IDLE" was inside the loop and could never run.
9. `requestCar` never added the hall floor to the car's stops.
10. Null case fell through after queueing (missing `return`).
11. Retrying a pending request through `requestCar` queued it again (duplicate), and the polled request never reached a car.

## 8. Follow-up interview questions
1. **What if all cars are busy?** The request waits in a FIFO queue and idle cars drain it.
2. **A car going up passes floor 5 and someone presses UP there?** It stops on the way, because 5 is added to `upStops` above the car.
3. **Someone at floor 3 presses DOWN while the car is at 6 going up?** The car finishes its up trip first. Floor 3 goes into `downStops`.
4. **Why `TreeSet`?** Sorted, no duplicates, and `ceiling`/`floor` give the next stop in O(log n).
5. **Why not `PriorityQueue`?** It only exposes the smallest item, allows duplicates, and cannot ask for the nearest floor above or below a number.
6. **How do you add a new scheduling rule?** Implement `SchedulingStrategy` (Open/Closed).
7. **Two requests at the same moment?** Make pick-and-assign atomic, or give each car a controller with its own queue.
8. **Where is capacity enforced?** At boarding, so an overloaded car cannot exist.
9. **SCAN versus LOOK?** SCAN goes to the end of the building before reversing. LOOK reverses at the last stop. LOOK wastes less.
10. **How to avoid starvation?** Serve in the current direction, then reverse, so every stop is reached within one sweep.
11. **Why a controller per car?** Each car runs on its own thread without sharing stop lists, and `ElevatorCar` goes back to holding state only.
12. **When would you use the State pattern?** When each state needs different behavior for the same action (for example "open door" while moving is ignored).
13. **Emergency stop, maintenance mode?** Add states `EMERGENCY` and `MAINTENANCE`. The strategy skips cars in those states.

## 9. Usage example
```java
ElevatorCar car = new ElevatorCar(UUID.randomUUID().toString(), 3, Direction.IDLE);
car.addStops(7);
car.addStops(2);

List<ElevatorCar> cars = new ArrayList<>();
cars.add(car);
ElevatorSystem system = new ElevatorSystem(cars, new NearestCarStrategy());

system.requestCar(new ExternalRequest(5, Direction.UP));
// stops printed in order: 5, 7, 2
// final floor 2, direction IDLE, state IDLE
```
