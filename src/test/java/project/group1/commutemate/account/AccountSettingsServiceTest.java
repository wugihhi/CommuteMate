package project.group1.commutemate.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import project.group1.commutemate.chat.RideChatReadStateRepository;
import project.group1.commutemate.chat.RideMessageRepository;
import project.group1.commutemate.notification.NotificationRepository;
import project.group1.commutemate.ride.Ride;
import project.group1.commutemate.ride.RideRepository;
import project.group1.commutemate.riderequest.RequestStatus;
import project.group1.commutemate.riderequest.RideRequest;
import project.group1.commutemate.riderequest.RideRequestRepository;

@ExtendWith(MockitoExtension.class)
class AccountSettingsServiceTest {

    private static final String EMAIL = "rider@sfu.ca";

    @Mock UserRepository userRepository;
    @Mock UserAvatarRepository avatarRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock ProfileUpdateService profileUpdateService;
    @Mock RideRepository rideRepository;
    @Mock RideRequestRepository requestRepository;
    @Mock NotificationRepository notificationRepository;
    @Mock RideMessageRepository messageRepository;
    @Mock RideChatReadStateRepository readStateRepository;

    private AccountSettingsService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new AccountSettingsService(userRepository, avatarRepository, passwordEncoder, profileUpdateService,
                rideRepository, requestRepository, notificationRepository, messageRepository, readStateRepository);
        user = new User();
        user.setEmail(EMAIL);
        user.setName("Riley", "Rider");
        user.setUsername("riley");
        user.setPassword("encoded");
        user.setRole(Role.RIDER);
        ReflectionTestUtils.setField(user, "id", 1L);
        org.mockito.Mockito.lenient().when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
    }

    @Test
    void enablingDriverUpgradesCapabilityWithoutCreatingAnotherAccount() {
        service.enableDriver(EMAIL);

        assertEquals(Role.DRIVER, user.getRole());
        verify(userRepository).save(user);
    }

    @Test
    void changingEmailUpdatesEveryEmailKeyedDomainCopy() {
        UpdateEmailRequest request = new UpdateEmailRequest();
        request.setNewEmail("new.rider@sfu.ca");
        request.setCurrentPassword("secret");
        when(passwordEncoder.matches("secret", "encoded")).thenReturn(true);
        when(userRepository.findByEmailIgnoreCase("new.rider@sfu.ca")).thenReturn(Optional.empty());

        String result = service.changeEmail(EMAIL, request);

        assertEquals("new.rider@sfu.ca", result);
        assertEquals("new.rider@sfu.ca", user.getEmail());
        verify(rideRepository).updateDriverEmail(EMAIL, "new.rider@sfu.ca");
        verify(requestRepository).updateRiderEmail(EMAIL, "new.rider@sfu.ca");
        verify(notificationRepository).updateRecipientEmail(EMAIL, "new.rider@sfu.ca");
        verify(messageRepository).updateSenderEmail(EMAIL, "new.rider@sfu.ca");
        verify(readStateRepository).updateReaderEmail(EMAIL, "new.rider@sfu.ca");
    }

    @Test
    void duplicateUsernameIsRejected() {
        User someoneElse = new User();
        someoneElse.setEmail("other@sfu.ca");
        someoneElse.setUsername("taken");
        when(userRepository.findByUsernameIgnoreCase("taken")).thenReturn(Optional.of(someoneElse));

        UpdateIdentityRequest request = new UpdateIdentityRequest("Riley", "Rider", "taken");

        AccountSettingsException ex = assertThrows(AccountSettingsException.class,
                () -> service.updateIdentity(EMAIL, request));
        assertEquals("That CommuteMate ID is already taken.", ex.getMessage());
    }

    @Test
    void avatarRejectsSpoofedContentType() {
        MockMultipartFile fakePng = new MockMultipartFile(
                "avatar", "avatar.png", "image/png", "not really png".getBytes());

        AccountSettingsException ex = assertThrows(AccountSettingsException.class,
                () -> service.updateAvatar(EMAIL, fakePng));
        assertEquals("The uploaded file does not appear to be a valid image.", ex.getMessage());
    }

    @Test
    void deletingRiderReleasesReservedSeatAndRemovesActiveRequest() {
        user.setRole(Role.RIDER);
        when(passwordEncoder.matches("secret", "encoded")).thenReturn(true);
        when(messageRepository.findBySenderEmailIgnoreCase(EMAIL)).thenReturn(List.of());

        Ride ride = new Ride("driver@sfu.ca", "Driver", "DR", "Metrotown", "SFU Burnaby",
                LocalDateTime.of(2026, 9, 1, 8, 0), 3, 1, 5, 29, 79,
                "2022 Toyota Corolla", 5.0, null);
        RideRequest active = new RideRequest(ride, EMAIL, "Riley Rider");
        active.setStatus(RequestStatus.CONFIRMED);
        when(requestRepository.findByRiderEmailIgnoreCaseOrderByUpdatedAtDesc(EMAIL))
                .thenReturn(List.of(active));

        DeleteAccountRequest request = new DeleteAccountRequest();
        request.setCurrentPassword("secret");
        request.setConfirmation("DELETE");

        service.deleteAccount(EMAIL, request);

        assertEquals(0, ride.getSeatsTaken());
        verify(rideRepository).save(ride);
        verify(requestRepository).delete(active);
        verify(userRepository).delete(user);
    }

    @Test
    void completedRiderHistoryIsAnonymizedInsteadOfDeleted() {
        user.setRole(Role.RIDER);
        when(passwordEncoder.matches("secret", "encoded")).thenReturn(true);
        when(messageRepository.findBySenderEmailIgnoreCase(EMAIL)).thenReturn(List.of());

        Ride ride = new Ride("driver@sfu.ca", "Driver", "DR", "Metrotown", "SFU Burnaby",
                LocalDateTime.of(2026, 8, 1, 8, 0), 3, 1, 5, 29, 79,
                "2022 Toyota Corolla", 5.0, null);
        RideRequest completed = new RideRequest(ride, EMAIL, "Riley Rider");
        completed.setStatus(RequestStatus.COMPLETED);
        when(requestRepository.findByRiderEmailIgnoreCaseOrderByUpdatedAtDesc(EMAIL))
                .thenReturn(List.of(completed));

        DeleteAccountRequest request = new DeleteAccountRequest();
        request.setCurrentPassword("secret");
        request.setConfirmation("DELETE");

        service.deleteAccount(EMAIL, request);

        assertEquals("Deleted member", completed.getRiderName());
        verify(requestRepository).save(completed);
        verify(requestRepository, never()).delete(completed);
        verify(userRepository).delete(user);
    }

    @Test
    void deletingDriverAlsoCleansTheirRiderRequests() {
        user.setRole(Role.DRIVER);
        when(passwordEncoder.matches("secret", "encoded")).thenReturn(true);
        when(messageRepository.findBySenderEmailIgnoreCase(EMAIL)).thenReturn(List.of());
        when(rideRepository.findByDriverEmailIgnoreCase(EMAIL)).thenReturn(List.of());

        Ride ride = new Ride("other-driver@sfu.ca", "Other Driver", "OD", "Metrotown", "SFU Burnaby",
                LocalDateTime.of(2026, 9, 1, 8, 0), 3, 1, 5, 29, 79,
                "2022 Toyota Corolla", 5.0, null);
        RideRequest active = new RideRequest(ride, EMAIL, "Riley Rider");
        active.setStatus(RequestStatus.CONFIRMED);
        when(requestRepository.findByRiderEmailIgnoreCaseOrderByUpdatedAtDesc(EMAIL))
                .thenReturn(List.of(active));

        DeleteAccountRequest request = new DeleteAccountRequest();
        request.setCurrentPassword("secret");
        request.setConfirmation("DELETE");

        service.deleteAccount(EMAIL, request);

        verify(requestRepository).delete(active);
        verify(userRepository).delete(user);
    }

    @Test
    void deletingDriverKeepsCompletedHistoryButRemovesActiveRequestsFromRetainedRide() {
        user.setRole(Role.DRIVER);
        when(passwordEncoder.matches("secret", "encoded")).thenReturn(true);
        when(messageRepository.findBySenderEmailIgnoreCase(EMAIL)).thenReturn(List.of());

        Ride ride = new Ride(EMAIL, "Riley Rider", "RR", "Metrotown", "SFU Burnaby",
                LocalDateTime.of(2026, 8, 1, 8, 0), 3, 2, 5, 29, 79,
                "2022 Toyota Corolla", 5.0, null);
        RideRequest completed = new RideRequest(ride, "done@sfu.ca", "Done Rider");
        completed.setStatus(RequestStatus.COMPLETED);
        RideRequest confirmed = new RideRequest(ride, "active@sfu.ca", "Active Rider");
        confirmed.setStatus(RequestStatus.CONFIRMED);
        RideRequest pending = new RideRequest(ride, "pending@sfu.ca", "Pending Rider");
        ride.getRequests().add(completed);
        ride.getRequests().add(confirmed);
        ride.getRequests().add(pending);
        when(rideRepository.findByDriverEmailIgnoreCase(EMAIL)).thenReturn(List.of(ride));

        DeleteAccountRequest request = new DeleteAccountRequest();
        request.setCurrentPassword("secret");
        request.setConfirmation("DELETE");

        service.deleteAccount(EMAIL, request);

        assertEquals(List.of(completed), ride.getRequests());
        assertEquals(1, ride.getSeatsTaken());
        assertEquals("Deleted member", ride.getDriver());
        verify(rideRepository).save(ride);
        verify(rideRepository, never()).delete(ride);
        verify(userRepository).delete(user);
    }

    @Test
    void validPngAvatarIsStored() {
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01};
        MockMultipartFile file = new MockMultipartFile("avatar", "avatar.png", "image/png", png);

        service.updateAvatar(EMAIL, file);

        verify(avatarRepository).save(org.mockito.ArgumentMatchers.argThat(avatar ->
                avatar.getUserId().equals(1L)
                        && "image/png".equals(avatar.getContentType())
                        && avatar.getData().length == png.length));
        assertEquals(true, user.hasAvatar());
        verify(userRepository).save(user);
    }
}
