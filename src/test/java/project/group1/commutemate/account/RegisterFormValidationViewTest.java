package project.group1.commutemate.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = RegisterController.class)
@AutoConfigureMockMvc(addFilters = false)
class RegisterFormValidationViewTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @Test
    void invalidRegistrationKeepsSafeValuesAndMarksInvalidFields() throws Exception {
        when(userRepository.findByEmailIgnoreCase("alex@example.com")).thenReturn(Optional.empty());

        String html = mockMvc.perform(post("/register")
                        .param("fullName", "Alex Chen")
                        .param("email", "alex@example.com")
                        .param("password", "123"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth"))
                .andExpect(model().attribute("fullName", "Alex Chen"))
                .andExpect(model().attribute("email", "alex@example.com"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertTrue(html.contains("value=\"Alex Chen\""));
        assertTrue(html.contains("value=\"alex@example.com\""));
        assertTrue(html.contains("field-error"));
        assertFalse(html.contains("name=\"role\""));
        assertFalse(html.contains("value=\"123\""), "passwords must never be re-rendered");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void simultaneousDuplicateRegistrationReturnsFriendlyEmailErrorInsteadOf500() throws Exception {
        User alreadyCreated = new User();
        alreadyCreated.setEmail("alex@sfu.ca");
        when(userRepository.findByEmailIgnoreCase("alex@sfu.ca"))
                .thenReturn(Optional.empty(), Optional.of(alreadyCreated));
        when(passwordEncoder.encode("Password123")).thenReturn("encoded");
        doThrow(new DataIntegrityViolationException("duplicate email"))
                .when(userRepository).save(any(User.class));

        mockMvc.perform(post("/register")
                        .param("fullName", "Alex Chen")
                        .param("email", "alex@sfu.ca")
                        .param("password", "Password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth"))
                .andExpect(model().attribute("mode", "signup"))
                .andExpect(model().attribute("fieldErrors",
                        org.hamcrest.Matchers.hasEntry(
                                "email", "An account with this email already exists")));
    }

    @Test
    void validRegistrationAlwaysCreatesRiderEvenIfRoleParameterIsForged() throws Exception {
        when(userRepository.findByEmailIgnoreCase("alex@sfu.ca")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("Password123")).thenReturn("encoded");

        mockMvc.perform(post("/register")
                        .param("fullName", "Alex Chen")
                        .param("email", "alex@sfu.ca")
                        .param("password", "Password123")
                        .param("role", "driver"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth?mode=login&registered"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals(Role.RIDER, captor.getValue().getRole());
        assertEquals("alex@sfu.ca", captor.getValue().getEmail());
    }
}
