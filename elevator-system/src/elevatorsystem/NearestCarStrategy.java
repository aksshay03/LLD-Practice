package elevatorsystem;

import java.util.List;

import static java.lang.Math.abs;

public class NearestCarStrategy implements SchedulingStrategy {

    @Override
    public ElevatorCar selectCar(List<ElevatorCar> elevatorList, ExternalRequest request) {
        int requestedFloor = request.getFloor();
        int floordiff = 1000000;
        ElevatorCar nearestCar = null;
        for (ElevatorCar elevatorCar : elevatorList) {
            if (abs(requestedFloor - elevatorCar.getCurrentFloor()) < floordiff && elevatorCar.getState() == State.IDLE) {
                floordiff = abs(requestedFloor - elevatorCar.getCurrentFloor());
                nearestCar = elevatorCar;

            }
        }
        return nearestCar;
    }
}
