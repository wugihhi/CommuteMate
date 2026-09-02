package project.group1.commutemate.account;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import project.group1.commutemate.account.Profile;
import project.group1.commutemate.reward.RewardSummary;
import project.group1.commutemate.account.Role;
import project.group1.commutemate.account.UserRepository;
import project.group1.commutemate.reward.RewardService;

/**
 * Resolves the signed-in member (if any) from the security context,
 * so public pages like the landing page can also reflect login state.
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;
    private final RewardService rewardService;

    public CurrentUserService(UserRepository userRepository, RewardService rewardService) {
        this.userRepository = userRepository;
        this.rewardService = rewardService;
    }

    /** Empty when the visitor is not logged in. */
    public Optional<Profile> currentProfile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(auth.getName())
                .map(u -> {
                    // Every member can ride. Driver-enabled members can also
                    // offer rides, so their profile total combines rewards from
                    // both sides of CommuteMate while Eco-Score remains driver-only.
                    int riderPoints = rewardService.totalPointsForRider(u.getEmail());
                    int points = riderPoints;
                    int ecoScore = 0;
                    if (u.getRole() == Role.DRIVER) {
                        RewardSummary reward = rewardService.summaryForDriver(u.getEmail());
                        points += reward.totalPoints();
                        ecoScore = reward.averageEcoScore();
                    }
                    return new Profile(
                            u.getEmail(),
                            u.getFullName(),
                            u.getUsername(),
                            u.getRole(),
                            points,
                            ecoScore,
                            u.hasAvatar());
                });
    }
}
