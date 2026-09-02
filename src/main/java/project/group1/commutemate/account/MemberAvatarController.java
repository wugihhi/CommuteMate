package project.group1.commutemate.account;

import java.security.Principal;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import project.group1.commutemate.ride.RideRepository;
import project.group1.commutemate.riderequest.RideRequest;
import project.group1.commutemate.riderequest.RideRequestRepository;

/**
 * Read-only avatar endpoints for member identities already visible in a ride context.
 *
 * <p>The URLs deliberately use ride/request ids rather than exposing an email address in
 * image URLs. Page controllers preflight avatar presence so templates do not emit image
 * requests for members without photos; 404 remains the defensive response for stale/direct
 * avatar URLs.</p>
 */
@Controller
public class MemberAvatarController {

    private final RideRepository rideRepository;
    private final RideRequestRepository rideRequestRepository;
    private final UserRepository userRepository;
    private final UserAvatarRepository avatarRepository;

    public MemberAvatarController(RideRepository rideRepository,
                                  RideRequestRepository rideRequestRepository,
                                  UserRepository userRepository,
                                  UserAvatarRepository avatarRepository) {
        this.rideRepository = rideRepository;
        this.rideRequestRepository = rideRequestRepository;
        this.userRepository = userRepository;
        this.avatarRepository = avatarRepository;
    }

    @GetMapping("/rides/{rideId}/driver-avatar")
    public ResponseEntity<byte[]> driverAvatar(@PathVariable Long rideId) {
        return rideRepository.findById(rideId)
                .map(ride -> avatarForEmail(ride.getDriverEmail()))
                .orElseGet(MemberAvatarController::notFound);
    }

    @GetMapping("/ride-requests/{requestId}/rider-avatar")
    public ResponseEntity<byte[]> riderAvatar(@PathVariable Long requestId, Principal principal) {
        return rideRequestRepository.findByIdWithRide(requestId)
                .filter(request -> canViewRiderAvatar(request, principal))
                .map(request -> avatarForEmail(request.getRiderEmail()))
                .orElseGet(MemberAvatarController::notFound);
    }

    private boolean canViewRiderAvatar(RideRequest request,
                                       Principal principal) {
        if (principal == null || principal.getName() == null) {
            return false;
        }
        String viewerEmail = principal.getName();
        return request.getRiderEmail().equalsIgnoreCase(viewerEmail)
                || request.getRide().getDriverEmail().equalsIgnoreCase(viewerEmail);
    }

    private ResponseEntity<byte[]> avatarForEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .map(User::getId)
                .filter(id -> id != null)
                .flatMap(avatarRepository::findById)
                .map(MemberAvatarController::avatarResponse)
                .orElseGet(MemberAvatarController::notFound);
    }

    private static ResponseEntity<byte[]> avatarResponse(UserAvatar avatar) {
        MediaType type;
        try {
            type = MediaType.parseMediaType(avatar.getContentType());
        } catch (Exception ignored) {
            type = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(type)
                .body(avatar.getData());
    }

    private static ResponseEntity<byte[]> notFound() {
        return ResponseEntity.notFound().build();
    }
}
