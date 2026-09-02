package project.group1.commutemate.web;

import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import project.group1.commutemate.account.Profile;
import project.group1.commutemate.account.CurrentUserService;
import project.group1.commutemate.notification.NotificationService;

/**
 * Base class for pages behind the login wall (Epic 1).
 *
 * <p>Exposes the signed-in member as a {@code @ModelAttribute} so the shared
 * navigation fragment can render their name, email, and role-appropriate tabs.
 * Points and eco-score stay at their starting values until Epic 4 lands.</p>
 */
public abstract class AuthenticatedController {

    private static final String CURRENT_PROFILE_REQUEST_KEY =
            AuthenticatedController.class.getName() + ".currentProfile";

    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    protected AuthenticatedController(CurrentUserService currentUserService,
                                      NotificationService notificationService) {
        this.currentUserService = currentUserService;
        this.notificationService = notificationService;
    }

    @ModelAttribute("authenticated")
    public boolean authenticated() {
        return true;
    }

    @InitBinder("profile")
    public void disableProfileBinding(WebDataBinder binder) {
        binder.setAllowedFields();
    }

    protected final Profile requireCurrentProfile() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes != null) {
            Object cached = requestAttributes.getAttribute(
                    CURRENT_PROFILE_REQUEST_KEY, RequestAttributes.SCOPE_REQUEST);
            if (cached instanceof Profile profile) {
                return profile;
            }
        }

        Profile profile = currentUserService.currentProfile()
                .orElseThrow(() ->
                        new IllegalStateException("No signed-in member on a protected page"));
        if (requestAttributes != null) {
            requestAttributes.setAttribute(
                    CURRENT_PROFILE_REQUEST_KEY, profile, RequestAttributes.SCOPE_REQUEST);
        }
        return profile;
    }

    @ModelAttribute("profile")
    public Profile currentProfile() {
        return requireCurrentProfile();
    }

    // Epic 5: available on every authenticated page via the shared nav
    // fragment, so the bell icon's unread badge doesn't need every
    // controller to remember to add it individually.
    @ModelAttribute("unreadNotificationCount")
    public long unreadNotificationCount() {
        return notificationService.unreadCountFor(requireCurrentProfile().getEmail());
    }
}
