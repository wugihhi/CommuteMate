package project.group1.commutemate.account;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import project.group1.commutemate.ride.Ride;
import project.group1.commutemate.ride.RideRepository;
import project.group1.commutemate.riderequest.RequestStatus;
import project.group1.commutemate.riderequest.RideRequest;
import project.group1.commutemate.riderequest.RideRequestRepository;

@Service
public class ProfileRideHistoryService {

    private static final int RIDER_POINTS_PER_COMPLETED_RIDE = 10;

    private final RideRepository rideRepository;
    private final RideRequestRepository requestRepository;

    public ProfileRideHistoryService(RideRepository rideRepository, RideRequestRepository requestRepository) {
        this.rideRepository = rideRepository;
        this.requestRepository = requestRepository;
    }

    public List<CompletedRideView> completedRides(User user) {
        if (user.getRole() == Role.DRIVER) {
            return rideRepository.findByDriverEmailIgnoreCase(user.getEmail()).stream()
                    .filter(this::hasCompletedRider)
                    .sorted(Comparator.comparing(Ride::getDepartAt,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .map(ride -> new CompletedRideView(
                            ride.getId(), ride.getFrom(), ride.getTo(), ride.getDepartDate(), ride.getDepartTime(),
                            completedRiderLabel(ride), "Driver", ride.getPoints()))
                    .toList();
        }

        return requestRepository.findByRiderEmailIgnoreCaseOrderByUpdatedAtDesc(user.getEmail()).stream()
                .filter(request -> request.getStatus() == RequestStatus.COMPLETED)
                .map(RideRequest::getRide)
                .sorted(Comparator.comparing(Ride::getDepartAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(ride -> new CompletedRideView(
                        ride.getId(), ride.getFrom(), ride.getTo(), ride.getDepartDate(), ride.getDepartTime(),
                        ride.getDriver(), "Rider", RIDER_POINTS_PER_COMPLETED_RIDE))
                .toList();
    }

    private boolean hasCompletedRider(Ride ride) {
        return ride.getRequests().stream().anyMatch(request -> request.getStatus() == RequestStatus.COMPLETED);
    }

    private String completedRiderLabel(Ride ride) {
        long riders = ride.getRequests().stream()
                .filter(request -> request.getStatus() == RequestStatus.COMPLETED)
                .count();
        return riders == 1 ? "1 rider" : riders + " riders";
    }
}
