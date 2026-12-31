package elevatorsystem;

import java.util.TreeSet;

public class ElevatorCar {
    private String elevatorId;
    private final int minFloor = -2;
    private final int maxFloor = 9;
    private final int capacity = 8;
    private int currentFloor;
    private Direction direction;
    private State state = State.IDLE;
    private int totalPassengers = 0;
    private TreeSet<Integer> upStops = new TreeSet<>();
    private TreeSet<Integer> downStops = new TreeSet<>();

    public ElevatorCar(String elevatorId, int currentFloor, Direction direction) {
        this.elevatorId = elevatorId;
        this.currentFloor = currentFloor;
        this.direction = direction;
    }

    private void validateFloor(int requestedFloor) {
        if (requestedFloor < minFloor || requestedFloor > maxFloor)
            throw new IllegalArgumentException("Selected floor should be within " + minFloor + " and " + maxFloor);
    }

    public void moveUp(int floor) {
        validateFloor(floor);
        if (currentFloor > floor)
            throw new IllegalArgumentException("Unsupported Operation. Cannot move from " + currentFloor + " to " + floor);
        currentFloor = floor;
        System.out.println("Car " + elevatorId + " stopped at floor " + currentFloor);
        direction = Direction.UP;
        state = State.MOVING;
        openDoor();
        closeDoor();
        state = State.IDLE;
    }

    public void moveDown(int floor) {
        validateFloor(floor);
        if (currentFloor < floor)
            throw new IllegalArgumentException("Unsupported Operation. Cannot move from " + currentFloor + " to " + floor);
        currentFloor = floor;
        System.out.println("Car " + elevatorId + " stopped at floor " + currentFloor);
        direction = Direction.DOWN;
        state = State.MOVING;
        openDoor();
        closeDoor();
        state = State.IDLE;
    }

    public void openDoor() {
        state = State.DOOR_OPEN;
        direction = Direction.IDLE;
    }

    public void closeDoor() {
        state = State.DOOR_CLOSED;
        direction = Direction.IDLE;
    }

    public void selectFloor(int floor) {
        validateFloor(floor);
        if (currentFloor < floor) {
            moveUp(floor);
        } else if (currentFloor > floor) {
            moveDown(floor);
        }
    }

    public void boardPassengers(int count) {
        if (totalPassengers + count > capacity)
            throw new IllegalArgumentException("Cannot onboard " + count + " Passengers. Can only onboard " + (capacity - totalPassengers));

        totalPassengers += count;
    }

    public void leavePassengers(int count) {
        if (count > totalPassengers)
            throw new IllegalArgumentException("You cannot de-board passengers who are not there in the elevator car");
        totalPassengers -= count;
    }

    public void addStops(int floor ) {
        validateFloor(floor);
        if (currentFloor < floor) {
           upStops.add(floor);
        } else if (currentFloor > floor) {
            downStops.add(floor);
        }
    }

    public void processStops() {
        while (!upStops.isEmpty() || !downStops.isEmpty()) {
            if (direction == Direction.IDLE) {
                if (!upStops.isEmpty()) {
                    direction = Direction.UP;
                } else {
                    direction = Direction.DOWN;
                }
            }
            if (upStops.isEmpty() && !downStops.isEmpty()) {
                direction = Direction.DOWN;
            }
            if (!upStops.isEmpty() && downStops.isEmpty()) {
                direction = Direction.UP;
            }
            int floorToProcess;
            if (direction == Direction.UP && !upStops.isEmpty()) {
                if(upStops.ceiling(currentFloor) == null)
                {
                    direction = Direction.DOWN;
                    continue;
                }
                floorToProcess = upStops.ceiling(currentFloor);
                upStops.remove(floorToProcess);
                moveUp(floorToProcess);
                direction = Direction.UP;
            }

            if (direction == Direction.DOWN && !downStops.isEmpty()) {
                if(downStops.floor(currentFloor) == null)
                {
                   direction = Direction.UP;
                   continue;
                }
                floorToProcess = downStops.floor(currentFloor);
                downStops.remove(floorToProcess);
                moveDown(floorToProcess);
                direction = Direction.DOWN;
            }
        }
        if (upStops.isEmpty() && downStops.isEmpty()) {
            direction = Direction.IDLE;
            state = State.IDLE;
        }

    }

    public int getCurrentFloor() {
        return currentFloor;
    }

    public String getElevatorId() {
        return elevatorId;
    }

    public State getState() {
        return state;
    }

    public int getTotalPassengers() {
        return totalPassengers;
    }
    public Direction getDirection() {
        return direction;
    }
    public void setState(State state) {
        this.state = state;
    }

}
