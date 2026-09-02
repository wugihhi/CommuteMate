package project.group1.commutemate.account;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import project.group1.commutemate.notification.NotificationService;
import project.group1.commutemate.web.AuthenticatedController;

@Controller
public class ProfileController extends AuthenticatedController {

    private static final DateTimeFormatter MEMBER_SINCE_FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final UserRepository userRepository;
    private final UserAvatarRepository avatarRepository;
    private final AccountSettingsService accountSettingsService;
    private final ProfileRideHistoryService rideHistoryService;

    public ProfileController(UserRepository userRepository,
                             UserAvatarRepository avatarRepository,
                             CurrentUserService currentUserService,
                             NotificationService notificationService,
                             AccountSettingsService accountSettingsService,
                             ProfileRideHistoryService rideHistoryService) {
        super(currentUserService, notificationService);
        this.userRepository = userRepository;
        this.avatarRepository = avatarRepository;
        this.accountSettingsService = accountSettingsService;
        this.rideHistoryService = rideHistoryService;
    }

    @GetMapping("/profile")
    public String viewProfile(Model model) {
        return renderProfile(model);
    }

    @GetMapping("/profile/avatar")
    public ResponseEntity<byte[]> avatar() {
        User user = requireCurrentUser();
        if (!user.hasAvatar() || user.getId() == null) {
            return ResponseEntity.notFound().build();
        }
        UserAvatar avatar = avatarRepository.findById(user.getId()).orElse(null);
        if (avatar == null) {
            return ResponseEntity.notFound().build();
        }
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

    @PostMapping("/profile/identity")
    public String updateIdentity(@Valid @ModelAttribute("identityForm") UpdateIdentityRequest form,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("identityError", firstError(bindingResult));
            return renderProfileWithError(model, "personal");
        }
        try {
            accountSettingsService.updateIdentity(requireCurrentProfile().getEmail(), form);
            redirectAttributes.addFlashAttribute("identitySuccess", "Profile details updated.");
            return "redirect:/profile#personal";
        } catch (AccountSettingsException ex) {
            model.addAttribute("identityError", ex.getMessage());
            return renderProfileWithError(model, "personal");
        }
    }

    @PostMapping("/profile/email")
    public String updateEmail(@Valid @ModelAttribute("emailForm") UpdateEmailRequest form,
                              BindingResult bindingResult,
                              Model model,
                              HttpServletRequest request,
                              HttpServletResponse response,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("emailError", firstError(bindingResult));
            return renderProfileWithError(model, "email");
        }
        try {
            String newEmail = accountSettingsService.changeEmail(requireCurrentProfile().getEmail(), form);
            replaceAuthenticatedEmail(newEmail, request);
            expireRememberMe(response);
            redirectAttributes.addFlashAttribute("emailSuccess", "Sign-in email updated to " + newEmail + ".");
            return "redirect:/profile#email";
        } catch (AccountSettingsException ex) {
            model.addAttribute("emailError", ex.getMessage());
            return renderProfileWithError(model, "email");
        }
    }

    @PostMapping("/profile/password")
    public String updatePassword(@Valid @ModelAttribute("passwordForm") UpdatePasswordRequest form,
                                 BindingResult bindingResult,
                                 Model model,
                                 HttpServletResponse response,
                                 RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors() && !form.getNewPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "mismatch", "New passwords do not match.");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("passwordError", firstError(bindingResult));
            return renderProfileWithError(model, "security");
        }
        try {
            accountSettingsService.changePassword(requireCurrentProfile().getEmail(), form);
            expireRememberMe(response);
            redirectAttributes.addFlashAttribute("passwordSuccess", "Password updated.");
            return "redirect:/profile#security";
        } catch (AccountSettingsException ex) {
            model.addAttribute("passwordError", ex.getMessage());
            return renderProfileWithError(model, "security");
        }
    }

    @PostMapping("/profile/driver/enable")
    public String enableDriver(HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        Profile profile = requireCurrentProfile();
        accountSettingsService.enableDriver(profile.getEmail());
        grantDriverAuthorities(request);
        redirectAttributes.addFlashAttribute("driverSuccess",
                "Driver access enabled. You can still use every rider feature.");
        return "redirect:/profile#driving";
    }

    @PostMapping("/profile/vehicle")
    public String updateVehicle(@Valid @ModelAttribute("vehicleForm") UpdateVehicleRequest form,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("vehicleError", firstError(bindingResult));
            return renderProfileWithError(model, "vehicle");
        }
        try {
            accountSettingsService.updateVehicle(requireCurrentProfile().getEmail(), form);
            redirectAttributes.addFlashAttribute("vehicleSuccess", "Vehicle information updated.");
            return "redirect:/profile#vehicle";
        } catch (AccountSettingsException ex) {
            model.addAttribute("vehicleError", ex.getMessage());
            return renderProfileWithError(model, "vehicle");
        }
    }

    @PostMapping("/profile/avatar")
    public String updateAvatar(@RequestParam("avatar") MultipartFile avatar,
                               RedirectAttributes redirectAttributes) {
        try {
            accountSettingsService.updateAvatar(requireCurrentProfile().getEmail(), avatar);
            redirectAttributes.addFlashAttribute("avatarSuccess", "Profile photo updated.");
        } catch (AccountSettingsException ex) {
            redirectAttributes.addFlashAttribute("avatarError", ex.getMessage());
        }
        return "redirect:/profile#photo-settings";
    }

    @PostMapping("/profile/avatar/remove")
    public String removeAvatar(RedirectAttributes redirectAttributes) {
        accountSettingsService.removeAvatar(requireCurrentProfile().getEmail());
        redirectAttributes.addFlashAttribute("avatarSuccess", "Profile photo removed.");
        return "redirect:/profile#photo-settings";
    }

    @PostMapping("/profile/delete")
    public String deleteAccount(@Valid @ModelAttribute("deleteForm") DeleteAccountRequest form,
                                BindingResult bindingResult,
                                Model model,
                                HttpServletRequest request,
                                HttpServletResponse response) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("deleteError", firstError(bindingResult));
            return renderProfileWithError(model, "danger");
        }
        try {
            accountSettingsService.deleteAccount(requireCurrentProfile().getEmail(), form);
            SecurityContextHolder.clearContext();
            if (request.getSession(false) != null) {
                request.getSession(false).invalidate();
            }
            expireRememberMe(response);
            return "redirect:/auth?deleted";
        } catch (AccountSettingsException ex) {
            model.addAttribute("deleteError", ex.getMessage());
            return renderProfileWithError(model, "danger");
        }
    }

    private String renderProfileWithError(Model model, String section) {
        model.addAttribute("profileErrorSection", section);
        return renderProfile(model);
    }

    private String renderProfile(Model model) {
        User user = requireCurrentUser();
        List<CompletedRideView> completedRides = rideHistoryService.completedRides(user);

        model.addAttribute("account", user);
        model.addAttribute("completedRides", completedRides);
        model.addAttribute("completedRideCount", completedRides.size());
        model.addAttribute("memberSince", memberSince(user));

        if (!model.containsAttribute("identityForm")) {
            model.addAttribute("identityForm",
                    new UpdateIdentityRequest(user.getFirstName(), user.getLastName(), user.getUsername()));
        }
        if (!model.containsAttribute("emailForm")) {
            UpdateEmailRequest emailForm = new UpdateEmailRequest();
            emailForm.setNewEmail(user.getEmail());
            model.addAttribute("emailForm", emailForm);
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new UpdatePasswordRequest());
        }
        if (!model.containsAttribute("vehicleForm")) {
            model.addAttribute("vehicleForm", new UpdateVehicleRequest(
                    user.getVehicleMake(), user.getVehicleModel(), user.getVehicleYear(),
                    user.getVehicleColor(), user.getVehiclePlate()));
        }
        if (!model.containsAttribute("deleteForm")) {
            model.addAttribute("deleteForm", new DeleteAccountRequest());
        }
        return "profile";
    }

    private User requireCurrentUser() {
        return userRepository.findByEmailIgnoreCase(requireCurrentProfile().getEmail())
                .orElseThrow(() -> new IllegalStateException("Signed-in member has no account row"));
    }

    private String memberSince(User user) {
        if (user.getCreatedAt() == null) {
            return "Recently joined";
        }
        return "Member since " + user.getCreatedAt()
                .atZone(ZoneId.of("America/Vancouver"))
                .format(MEMBER_SINCE_FORMAT);
    }

    private String firstError(BindingResult bindingResult) {
        return bindingResult.getAllErrors().isEmpty()
                ? "Please check the form and try again."
                : bindingResult.getAllErrors().get(0).getDefaultMessage();
    }

    private void expireRememberMe(HttpServletResponse response) {
        Cookie rememberMe = new Cookie("remember-me", "");
        rememberMe.setPath("/");
        rememberMe.setMaxAge(0);
        rememberMe.setHttpOnly(true);
        response.addCookie(rememberMe);
    }

    private void grantDriverAuthorities(HttpServletRequest request) {
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        if (current == null) {
            return;
        }
        UsernamePasswordAuthenticationToken replacement = new UsernamePasswordAuthenticationToken(
                current.getPrincipal(),
                current.getCredentials(),
                List.of(new SimpleGrantedAuthority("ROLE_RIDER"),
                        new SimpleGrantedAuthority("ROLE_DRIVER")));
        replacement.setDetails(current.getDetails());
        SecurityContextHolder.getContext().setAuthentication(replacement);
        if (request.getSession(false) != null) {
            request.getSession(false).setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    SecurityContextHolder.getContext());
        }
    }

    private void replaceAuthenticatedEmail(String newEmail, HttpServletRequest request) {
        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        Collection<? extends GrantedAuthority> authorities = current == null
                ? Collections.emptyList()
                : current.getAuthorities();
        UsernamePasswordAuthenticationToken replacement = new UsernamePasswordAuthenticationToken(
                newEmail, current == null ? null : current.getCredentials(), authorities);
        if (current != null) {
            replacement.setDetails(current.getDetails());
        }
        SecurityContextHolder.getContext().setAuthentication(replacement);
        if (request.getSession(false) != null) {
            request.getSession(false).setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    SecurityContextHolder.getContext());
        }
    }
}
