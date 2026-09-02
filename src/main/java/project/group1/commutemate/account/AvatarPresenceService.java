package project.group1.commutemate.account;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import project.group1.commutemate.ride.Ride;
import project.group1.commutemate.riderequest.RideRequest;

/**
 * Resolves which ride/request avatar images actually exist before rendering a page.
 *
 * <p>This avoids emitting image tags that are guaranteed to return 404. The lookup is
 * batched into one lightweight query against the users table and never loads avatar blobs.</p>
 */
@Service
@Transactional(readOnly = true)
public class AvatarPresenceService {

    private final UserRepository userRepository;

    public AvatarPresenceService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Set<Long> rideIdsWithDriverAvatars(Collection<Ride> rides) {
        if (rides == null || rides.isEmpty()) {
            return Set.of();
        }

        Set<String> emails = new LinkedHashSet<>();
        for (Ride ride : rides) {
            if (ride != null && ride.getDriverEmail() != null && !ride.getDriverEmail().isBlank()) {
                emails.add(normalize(ride.getDriverEmail()));
            }
        }
        Set<String> avatarEmails = avatarEmails(emails);
        if (avatarEmails.isEmpty()) {
            return Set.of();
        }

        Set<Long> rideIds = new LinkedHashSet<>();
        for (Ride ride : rides) {
            if (ride != null && ride.getId() != null && ride.getDriverEmail() != null
                    && avatarEmails.contains(normalize(ride.getDriverEmail()))) {
                rideIds.add(ride.getId());
            }
        }
        return Set.copyOf(rideIds);
    }

    public Set<Long> requestIdsWithRiderAvatars(Collection<RideRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return Set.of();
        }

        Set<String> emails = new LinkedHashSet<>();
        for (RideRequest request : requests) {
            if (request != null && request.getRiderEmail() != null && !request.getRiderEmail().isBlank()) {
                emails.add(normalize(request.getRiderEmail()));
            }
        }
        Set<String> avatarEmails = avatarEmails(emails);
        if (avatarEmails.isEmpty()) {
            return Set.of();
        }

        Set<Long> requestIds = new LinkedHashSet<>();
        for (RideRequest request : requests) {
            if (request != null && request.getId() != null && request.getRiderEmail() != null
                    && avatarEmails.contains(normalize(request.getRiderEmail()))) {
                requestIds.add(request.getId());
            }
        }
        return Set.copyOf(requestIds);
    }

    private Set<String> avatarEmails(Set<String> normalizedEmails) {
        if (normalizedEmails.isEmpty()) {
            return Set.of();
        }
        List<String> matches = userRepository.findAvatarPresentEmails(normalizedEmails);
        if (matches == null || matches.isEmpty()) {
            return Set.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String email : matches) {
            if (email != null && !email.isBlank()) {
                normalized.add(normalize(email));
            }
        }
        return Set.copyOf(normalized);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
