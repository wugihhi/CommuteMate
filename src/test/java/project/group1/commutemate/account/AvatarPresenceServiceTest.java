package project.group1.commutemate.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import project.group1.commutemate.ride.Ride;
import project.group1.commutemate.riderequest.RideRequest;

class AvatarPresenceServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final AvatarPresenceService service = new AvatarPresenceService(userRepository);

    @Test
    void resolvesDriverAvatarRideIdsWithOneBatchedUserLookup() {
        Ride withAvatar = ride(10L, "Driver@SFU.ca");
        Ride sameDriver = ride(11L, "driver@sfu.ca");
        Ride withoutAvatar = ride(12L, "other@sfu.ca");

        when(userRepository.findAvatarPresentEmails(Set.of("driver@sfu.ca", "other@sfu.ca")))
                .thenReturn(List.of("driver@sfu.ca"));

        assertEquals(Set.of(10L, 11L),
                service.rideIdsWithDriverAvatars(List.of(withAvatar, sameDriver, withoutAvatar)));
        verify(userRepository).findAvatarPresentEmails(Set.of("driver@sfu.ca", "other@sfu.ca"));
    }

    @Test
    void resolvesRiderAvatarRequestIdsWithoutLoadingAvatarBlobs() {
        RideRequest withAvatar = request(21L, "rider@sfu.ca");
        RideRequest withoutAvatar = request(22L, "other@sfu.ca");

        when(userRepository.findAvatarPresentEmails(Set.of("rider@sfu.ca", "other@sfu.ca")))
                .thenReturn(List.of("rider@sfu.ca"));

        assertEquals(Set.of(21L),
                service.requestIdsWithRiderAvatars(List.of(withAvatar, withoutAvatar)));
    }

    @Test
    void emptyCollectionsSkipDatabaseLookup() {
        assertEquals(Set.of(), service.rideIdsWithDriverAvatars(List.of()));
        assertEquals(Set.of(), service.requestIdsWithRiderAvatars(List.of()));
        verifyNoInteractions(userRepository);
    }

    private static Ride ride(Long id, String driverEmail) {
        Ride ride = new Ride(driverEmail, "Driver", "D",
                "Metrotown Station", "SFU Burnaby — AQ",
                LocalDateTime.of(2026, 9, 3, 8, 15), 3, 0, 4, 25, 82,
                "Test car", 4.8, null);
        ride.setId(id);
        return ride;
    }

    private static RideRequest request(Long id, String riderEmail) {
        RideRequest request = new RideRequest(ride(99L, "driver@sfu.ca"), riderEmail, "Rider");
        request.setId(id);
        return request;
    }
}
