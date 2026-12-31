package elevatorsystem;

import java.util.*;


public class ElevatorSystem {
    private List<ElevatorCar> elevatorList = new ArrayList<>();
    private SchedulingStrategy strategy;
    private Queue<ExternalRequest> pendingRequest = new ArrayDeque<>();

    public ElevatorSystem(List<ElevatorCar> elevatorList, SchedulingStrategy strategy) {
        this.elevatorList = elevatorList;
        this.strategy = strategy;
    }

    public ElevatorCar requestCar(ExternalRequest request) {
        ElevatorCar nearestCar = strategy.selectCar(elevatorList, request);

        if (nearestCar == null)
        {
            pendingRequest.add(request);
            System.out.println("All Elevators are buys now. Added the request in the queue");
            return null;
        }
        nearestCar.addStops(request.getFloor());
        nearestCar.processStops();
        return nearestCar;
    }
    public ElevatorCar processPendingRequest()
    {
        if(pendingRequest.isEmpty())
        {
           System.out.println("No pending request available in the queue");
           return null;
        }
        ExternalRequest request = pendingRequest.peek();
        ElevatorCar nearestCar = strategy.selectCar(elevatorList, request);
        if(nearestCar==null)
            return null;
        pendingRequest.poll();
        nearestCar.addStops(request.getFloor());
        nearestCar.processStops();
        return nearestCar;
    }
    public int getPendingCount() {
        return pendingRequest.size();
    }
}
