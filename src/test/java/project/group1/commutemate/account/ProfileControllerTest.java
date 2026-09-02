package project.group1.commutemate.account;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import project.group1.commutemate.notification.NotificationService;

@WebMvcTest(controllers = ProfileController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProfileControllerTest {

    private static final String SIGNED_IN_EMAIL = "rider@sfu.ca";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private UserAvatarRepository avatarRepository;

    @MockitoBean
    private CurrentUserService currentUserService;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private AccountSettingsService accountSettingsService;

    @MockitoBean
    private ProfileRideHistoryService rideHistoryService;

    private User storedUser;

    @BeforeEach
    void signedInAsRider() {
        storedUser = new User();
        storedUser.setEmail(SIGNED_IN_EMAIL);
        storedUser.setName("Riley", "Rider");
        storedUser.setUsername("riley.rider");
        storedUser.setPassword("encoded-old-password");
        storedUser.setRole(Role.RIDER);
        storedUser.setCreatedAt(Instant.parse("2026-01-15T12:00:00Z"));

        when(currentUserService.currentProfile())
                .thenReturn(Optional.of(new Profile(
                        SIGNED_IN_EMAIL, "Riley Rider", "riley.rider", Role.RIDER, 42, 0, false)));
        when(notificationService.unreadCountFor(SIGNED_IN_EMAIL)).thenReturn(0L);
        when(userRepository.findByEmailIgnoreCase(SIGNED_IN_EMAIL)).thenReturn(Optional.of(storedUser));
        when(rideHistoryService.completedRides(storedUser)).thenReturn(List.of(
                new CompletedRideView(7L, "Metrotown", "SFU Burnaby", "Aug 20, 2026", "8:10 AM", "Alex Driver", "Rider", 10)));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void profilePageShowsNewAccountExperience() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Riley Rider")))
                .andExpect(content().string(containsString("@riley.rider")))
                .andExpect(content().string(containsString("Completed rides")))
                .andExpect(content().string(containsString("Metrotown")))
                .andExpect(content().string(containsString("Sign-in email")))
                .andExpect(content().string(containsString("Become a driver")))
                .andExpect(content().string(containsString("Keep all Rider features")))
                .andExpect(content().string(containsString("Danger zone")));
    }

    @Test
    void enablingDriverKeepsRiderAuthorityAndAddsDriverAuthority() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        SIGNED_IN_EMAIL, "unused", List.of(new SimpleGrantedAuthority("ROLE_RIDER"))));

        mockMvc.perform(post("/profile/driver/enable"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile#driving"))
                .andExpect(flash().attribute("driverSuccess",
                        "Driver access enabled. You can still use every rider feature."));

        verify(accountSettingsService).enableDriver(SIGNED_IN_EMAIL);
        List<String> authorities = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        assertEquals(2, authorities.size());
        assertTrue(authorities.contains("ROLE_RIDER"));
        assertTrue(authorities.contains("ROLE_DRIVER"));
    }

    @Test
    void identityUpdateUsesSeparateNameFieldsAndUsername() throws Exception {
        mockMvc.perform(post("/profile/identity")
                        .param("firstName", "Riley")
                        .param("lastName", "Stone")
                        .param("username", "riley.stone"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile#personal"))
                .andExpect(flash().attribute("identitySuccess", "Profile details updated."));

        verify(accountSettingsService).updateIdentity(any(), any(UpdateIdentityRequest.class));
    }

    @Test
    void invalidUsernameIsRejectedBeforeService() throws Exception {
        mockMvc.perform(post("/profile/identity")
                        .param("firstName", "Riley")
                        .param("lastName", "Stone")
                        .param("username", "bad id!"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("letters, numbers, periods, and underscores")))
                .andExpect(content().string(containsString("data-profile-error=\"true\"")))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")));

        verify(accountSettingsService, never()).updateIdentity(any(), any());
    }

    @Test
    void changeEmailRedirectsBackToEmailSection() throws Exception {
        UpdateEmailRequest expected = new UpdateEmailRequest();
        expected.setNewEmail("new@sfu.ca");
        expected.setCurrentPassword("old-password");
        when(accountSettingsService.changeEmail(any(), any(UpdateEmailRequest.class))).thenReturn("new@sfu.ca");

        mockMvc.perform(post("/profile/email")
                        .param("newEmail", "new@sfu.ca")
                        .param("currentPassword", "old-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile#email"))
                .andExpect(flash().attribute("emailSuccess", "Sign-in email updated to new@sfu.ca."));
    }

    @Test
    void mismatchedNewPasswordsAreRejected() throws Exception {
        mockMvc.perform(post("/profile/password")
                        .param("currentPassword", "old-password")
                        .param("newPassword", "newpass123")
                        .param("confirmPassword", "different123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("do not match")));

        verify(accountSettingsService, never()).changePassword(any(), any());
    }

    @Test
    void validPasswordUpdateDelegatesToService() throws Exception {
        mockMvc.perform(post("/profile/password")
                        .param("currentPassword", "old-password")
                        .param("newPassword", "newpass123")
                        .param("confirmPassword", "newpass123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile#security"))
                .andExpect(flash().attribute("passwordSuccess", "Password updated."));

        verify(accountSettingsService).changePassword(any(), any(UpdatePasswordRequest.class));
    }
}
