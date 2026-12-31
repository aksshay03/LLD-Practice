package elevatorsystem;

import java.util.List;

public interface SchedulingStrategy {
    ElevatorCar selectCar(List<ElevatorCar> elevatorList, ExternalRequest request);
}
