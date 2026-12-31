package elevatorsystem;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Main {
    public static void main(String[] args)
    {
        ElevatorCar car = new ElevatorCar(UUID.randomUUID().toString(), 3, Direction.IDLE);
        List<ElevatorCar> cars = new ArrayList<>();
        cars.add(car);
        ElevatorSystem system = new ElevatorSystem(cars, new NearestCarStrategy());

        // 1. car is busy, so the request must wait
        car.setState(State.MOVING);
        ElevatorCar result = system.requestCar(new ExternalRequest(5, Direction.UP));
        System.out.println("Result: " + result + ", pending: " + system.getPendingCount());

        // 2. still busy, retry must not duplicate or lose the request
        system.processPendingRequest();
        System.out.println("After retry while busy, pending: " + system.getPendingCount());

        // 3. car becomes free, the request must be served
        car.setState(State.IDLE);
        ElevatorCar served = system.processPendingRequest();
        System.out.println("Served by: " + (served == null ? "none" : served.getElevatorId()));
        System.out.println("Pending: " + system.getPendingCount());
        System.out.println("Final floor: " + car.getCurrentFloor());
    }
}