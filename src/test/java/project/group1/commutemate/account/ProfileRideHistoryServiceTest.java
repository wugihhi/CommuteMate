package project.group1.commutemate.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import project.group1.commutemate.ride.Ride;
import project.group1.commutemate.ride.RideRepository;
import project.group1.commutemate.riderequest.RequestStatus;
import project.group1.commutemate.riderequest.RideRequest;
import project.group1.commutemate.riderequest.RideRequestRepository;

@ExtendWith(MockitoExtension.class)
class ProfileRideHistoryServiceTest {

    @Mock RideRepository rideRepository;
    @Mock RideRequestRepository requestRepository;

    @Test
    void driverHistoryContainsOnlyRidesWithCompletedRiders() {
        User driver = user("driver@sfu.ca", Role.DRIVER);
        Ride completed = ride(1L, LocalDateTime.of(2026, 8, 20, 8, 0));
        RideRequest done = new RideRequest(completed, "rider@sfu.ca", "Rider One");
        done.setStatus(RequestStatus.COMPLETED);
        completed.getRequests().add(done);

        Ride pending = ride(2L, LocalDateTime.of(2026, 8, 21, 8, 0));
        RideRequest waiting = new RideRequest(pending, "other@sfu.ca", "Other Rider");
        waiting.setStatus(RequestStatus.CONFIRMED);
        pending.getRequests().add(waiting);

        when(rideRepository.findByDriverEmailIgnoreCase("driver@sfu.ca"))
                .thenReturn(List.of(pending, completed));

        List<CompletedRideView> history = new ProfileRideHistoryService(rideRepository, requestRepository)
                .completedRides(driver);

        assertEquals(1, history.size());
        assertEquals(1L, history.get(0).rideId());
        assertEquals("1 rider", history.get(0).companion());
    }

    @Test
    void riderHistoryContainsOnlyCompletedRequests() {
        User rider = user("rider@sfu.ca", Role.RIDER);
        Ride completedRide = ride(3L, LocalDateTime.of(2026, 8, 22, 9, 0));
        RideRequest completed = new RideRequest(completedRide, "rider@sfu.ca", "Rider");
        completed.setStatus(RequestStatus.COMPLETED);

        Ride otherRide = ride(4L, LocalDateTime.of(2026, 8, 23, 9, 0));
        RideRequest cancelled = new RideRequest(otherRide, "rider@sfu.ca", "Rider");
        cancelled.setStatus(RequestStatus.CANCELLED);

        when(requestRepository.findByRiderEmailIgnoreCaseOrderByUpdatedAtDesc("rider@sfu.ca"))
                .thenReturn(List.of(cancelled, completed));

        List<CompletedRideView> history = new ProfileRideHistoryService(rideRepository, requestRepository)
                .completedRides(rider);

        assertEquals(1, history.size());
        assertEquals(3L, history.get(0).rideId());
        assertEquals(10, history.get(0).points());
    }

    private User user(String email, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setFullName("Test Member");
        user.setRole(role);
        return user;
    }

    private Ride ride(Long id, LocalDateTime departAt) {
        Ride ride = new Ride("driver@sfu.ca", "Driver", "DR", "Metrotown", "SFU Burnaby",
                departAt, 3, 1, 5, 29, 79, "2022 Toyota Corolla", 5.0, null);
        ride.setId(id);
        return ride;
    }
}
