package project.group1.commutemate.account;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
        List<HistoryEntry> history = new ArrayList<>();
        addCompletedRiderRides(history, user.getEmail());
        if (user.getRole() == Role.DRIVER) {
            addCompletedDriverRides(history, user.getEmail());
        }

        history.sort(Comparator.comparing(
                HistoryEntry::departAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return history.stream().map(HistoryEntry::view).toList();
    }

    private void addCompletedDriverRides(List<HistoryEntry> history, String email) {
        for (Ride ride : rideRepository.findByDriverEmailIgnoreCase(email)) {
            if (!hasCompletedRider(ride)) {
                continue;
            }
            history.add(new HistoryEntry(ride.getDepartAt(), new CompletedRideView(
                    ride.getId(), ride.getFrom(), ride.getTo(), ride.getDepartDate(), ride.getDepartTime(),
                    completedRiderLabel(ride), "Driver", ride.getPoints())));
        }
    }

    private void addCompletedRiderRides(List<HistoryEntry> history, String email) {
        for (RideRequest request : requestRepository.findByRiderEmailIgnoreCaseOrderByUpdatedAtDesc(email)) {
            if (request.getStatus() != RequestStatus.COMPLETED) {
                continue;
            }
            Ride ride = request.getRide();
            history.add(new HistoryEntry(ride.getDepartAt(), new CompletedRideView(
                    ride.getId(), ride.getFrom(), ride.getTo(), ride.getDepartDate(), ride.getDepartTime(),
                    ride.getDriver(), "Rider", RIDER_POINTS_PER_COMPLETED_RIDE)));
        }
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

    private record HistoryEntry(LocalDateTime departAt, CompletedRideView view) {
    }
}
