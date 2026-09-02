package project.group1.commutemate.account;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import project.group1.commutemate.chat.RideChatReadStateRepository;
import project.group1.commutemate.chat.RideMessage;
import project.group1.commutemate.chat.RideMessageRepository;
import project.group1.commutemate.notification.NotificationRepository;
import project.group1.commutemate.ride.Ride;
import project.group1.commutemate.ride.RideRepository;
import project.group1.commutemate.riderequest.RequestStatus;
import project.group1.commutemate.riderequest.RideRequest;
import project.group1.commutemate.riderequest.RideRequestRepository;

@Service
public class AccountSettingsService {

    private static final long MAX_AVATAR_BYTES = 3L * 1024L * 1024L;
    private static final List<String> AVATAR_TYPES = List.of("image/jpeg", "image/png", "image/webp");

    private final UserRepository userRepository;
    private final UserAvatarRepository avatarRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfileUpdateService profileUpdateService;
    private final RideRepository rideRepository;
    private final RideRequestRepository requestRepository;
    private final NotificationRepository notificationRepository;
    private final RideMessageRepository messageRepository;
    private final RideChatReadStateRepository readStateRepository;

    public AccountSettingsService(UserRepository userRepository,
                                  UserAvatarRepository avatarRepository,
                                  PasswordEncoder passwordEncoder,
                                  ProfileUpdateService profileUpdateService,
                                  RideRepository rideRepository,
                                  RideRequestRepository requestRepository,
                                  NotificationRepository notificationRepository,
                                  RideMessageRepository messageRepository,
                                  RideChatReadStateRepository readStateRepository) {
        this.userRepository = userRepository;
        this.avatarRepository = avatarRepository;
        this.passwordEncoder = passwordEncoder;
        this.profileUpdateService = profileUpdateService;
        this.rideRepository = rideRepository;
        this.requestRepository = requestRepository;
        this.notificationRepository = notificationRepository;
        this.messageRepository = messageRepository;
        this.readStateRepository = readStateRepository;
    }

    @Transactional
    public void updateIdentity(String email, UpdateIdentityRequest request) {
        User user = requireUser(email);
        String username = normalizeUsername(request.getUsername());
        userRepository.findByUsernameIgnoreCase(username)
                .filter(found -> !sameUser(found, user))
                .ifPresent(found -> { throw new AccountSettingsException("That CommuteMate ID is already taken."); });

        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();
        String fullName = firstName + " " + lastName;

        profileUpdateService.renameUser(email, fullName);
        user.setName(firstName, lastName);
        user.setUsername(username);
        userRepository.save(user);
        messageRepository.updateSenderName(email, fullName);
    }

    @Transactional
    public String changeEmail(String currentEmail, UpdateEmailRequest request) {
        User user = requireUser(currentEmail);
        requirePassword(user, request.getCurrentPassword());

        String newEmail = normalizeEmail(request.getNewEmail());
        if (newEmail.equalsIgnoreCase(user.getEmail())) {
            throw new AccountSettingsException("That is already your sign-in email.");
        }
        userRepository.findByEmailIgnoreCase(newEmail)
                .ifPresent(found -> { throw new AccountSettingsException("An account with that email already exists."); });

        String oldEmail = user.getEmail();
        user.setEmail(newEmail);
        userRepository.save(user);

        rideRepository.updateDriverEmail(oldEmail, newEmail);
        requestRepository.updateRiderEmail(oldEmail, newEmail);
        notificationRepository.updateRecipientEmail(oldEmail, newEmail);
        messageRepository.updateSenderEmail(oldEmail, newEmail);
        readStateRepository.updateReaderEmail(oldEmail, newEmail);
        return newEmail;
    }

    @Transactional
    public void changePassword(String email, UpdatePasswordRequest request) {
        User user = requireUser(email);
        requirePassword(user, request.getCurrentPassword());
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new AccountSettingsException("Choose a password you have not already been using.");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Transactional
    public void enableDriver(String email) {
        User user = requireUser(email);
        if (user.getRole() == Role.DRIVER) {
            return;
        }
        user.setRole(Role.DRIVER);
        userRepository.save(user);
    }

    @Transactional
    public void updateVehicle(String email, UpdateVehicleRequest request) {
        User user = requireUser(email);
        if (user.getRole() != Role.DRIVER) {
            throw new AccountSettingsException("Vehicle settings are only available for drivers.");
        }
        user.setVehicleMake(request.getMake());
        user.setVehicleModel(request.getModel());
        user.setVehicleYear(request.getYear());
        user.setVehicleColor(request.getColor());
        user.setVehiclePlate(request.getPlate());
        userRepository.save(user);
    }

    @Transactional
    public void updateAvatar(String email, MultipartFile avatar) {
        if (avatar == null || avatar.isEmpty()) {
            throw new AccountSettingsException("Choose an image to upload.");
        }
        if (avatar.getSize() > MAX_AVATAR_BYTES) {
            throw new AccountSettingsException("Avatar must be 3 MB or smaller.");
        }
        String contentType = avatar.getContentType() == null ? "" : avatar.getContentType().toLowerCase(Locale.ROOT);
        if (!AVATAR_TYPES.contains(contentType)) {
            throw new AccountSettingsException("Use a JPG, PNG, or WebP image.");
        }
        try {
            byte[] bytes = avatar.getBytes();
            if (!matchesImageSignature(bytes, contentType)) {
                throw new AccountSettingsException("The uploaded file does not appear to be a valid image.");
            }
            User user = requireUser(email);
            if (user.getId() == null) {
                throw new AccountSettingsException("Could not attach an avatar to this account.");
            }
            avatarRepository.save(new UserAvatar(user.getId(), bytes, contentType));
            user.setAvatarPresent(true);
            userRepository.save(user);
        } catch (AccountSettingsException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AccountSettingsException("Could not upload that image. Please try another file.");
        }
    }

    @Transactional
    public void removeAvatar(String email) {
        User user = requireUser(email);
        if (user.getId() != null) {
            avatarRepository.deleteById(user.getId());
        }
        user.setAvatarPresent(false);
        userRepository.save(user);
    }

    @Transactional
    public void deleteAccount(String email, DeleteAccountRequest request) {
        User user = requireUser(email);
        requirePassword(user, request.getCurrentPassword());

        String tombstone = "deleted+" + UUID.randomUUID() + "@commutemate.invalid";
        // Driver-enabled members are still riders, so clean both sides of
        // their account before deleting the user row.
        if (user.getRole() == Role.DRIVER) {
            deleteOrAnonymizeDriverRides(user.getEmail(), tombstone);
        }
        deleteOrAnonymizeRiderRequests(user.getEmail(), tombstone);

        for (RideMessage message : messageRepository.findBySenderEmailIgnoreCase(user.getEmail())) {
            message.setSenderEmail(tombstone);
            message.setSenderName("Deleted member");
        }
        notificationRepository.deleteByRecipientEmailIgnoreCase(user.getEmail());
        readStateRepository.deleteByReaderEmailIgnoreCase(user.getEmail());
        if (user.getId() != null) {
            avatarRepository.deleteById(user.getId());
        }
        userRepository.delete(user);
    }

    private void deleteOrAnonymizeDriverRides(String email, String tombstone) {
        for (Ride ride : rideRepository.findByDriverEmailIgnoreCase(email)) {
            boolean completed = ride.getRequests().stream()
                    .anyMatch(request -> request.getStatus() == RequestStatus.COMPLETED);
            if (!completed) {
                rideRepository.delete(ride);
                continue;
            }

            // Keep only immutable completed history. Any pending/confirmed/boarding
            // request would otherwise leave a live trip pointing at a deleted driver.
            // Removing from the managed collection uses Ride's orphanRemoval=true.
            for (RideRequest request : List.copyOf(ride.getRequests())) {
                if (request.getStatus() == RequestStatus.COMPLETED) {
                    continue;
                }
                if ((request.getStatus() == RequestStatus.CONFIRMED
                        || request.getStatus() == RequestStatus.BOARDING_CONFIRMED)
                        && ride.getSeatsTaken() > 0) {
                    ride.releaseSeat();
                }
                ride.getRequests().remove(request);
            }

            ride.setDriverEmail(tombstone);
            ride.setDriver("Deleted member");
            ride.setDriverInitials("DM");
            ride.setCar("Vehicle unavailable");
            rideRepository.save(ride);
        }
    }

    private void deleteOrAnonymizeRiderRequests(String email, String tombstone) {
        for (RideRequest request : requestRepository.findByRiderEmailIgnoreCaseOrderByUpdatedAtDesc(email)) {
            if (request.getStatus() == RequestStatus.COMPLETED) {
                request.setRiderEmail(tombstone);
                request.setRiderName("Deleted member");
                requestRepository.save(request);
                continue;
            }
            if (request.getStatus() == RequestStatus.CONFIRMED
                    || request.getStatus() == RequestStatus.BOARDING_CONFIRMED) {
                Ride ride = request.getRide();
                if (ride.getSeatsTaken() > 0) {
                    ride.releaseSeat();
                    rideRepository.save(ride);
                }
            }
            requestRepository.delete(request);
        }
    }

    private User requireUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalStateException("Signed-in member has no account row"));
    }

    private void requirePassword(User user, String password) {
        if (password == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new AccountSettingsException("Current password is incorrect.");
        }
    }

    private boolean sameUser(User a, User b) {
        if (a == b) return true;
        if (a.getId() != null && b.getId() != null) return a.getId().equals(b.getId());
        return a.getEmail() != null && a.getEmail().equalsIgnoreCase(b.getEmail());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private boolean matchesImageSignature(byte[] bytes, String contentType) {
        if ("image/png".equals(contentType)) {
            return bytes.length >= 8 && Arrays.equals(Arrays.copyOf(bytes, 8),
                    new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        }
        if ("image/jpeg".equals(contentType)) {
            return bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
        }
        if ("image/webp".equals(contentType)) {
            return bytes.length >= 12
                    && "RIFF".equals(new String(bytes, 0, 4, StandardCharsets.US_ASCII))
                    && "WEBP".equals(new String(bytes, 8, 4, StandardCharsets.US_ASCII));
        }
        return false;
    }
}
