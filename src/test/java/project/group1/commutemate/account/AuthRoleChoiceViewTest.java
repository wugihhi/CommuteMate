package project.group1.commutemate.account;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Guards the simplified rider-first registration UX. */
@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthRoleChoiceViewTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CurrentUserService currentUserService;

    @BeforeEach
    void signedOut() {
        when(currentUserService.currentProfile()).thenReturn(Optional.empty());
    }

    private String signUpPage() throws Exception {
        return mockMvc.perform(get("/auth").param("mode", "signup"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    @Test
    void loginFormCanBeSubmittedWithTheEnterKey() throws Exception {
        String html = mockMvc.perform(get("/auth"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertTrue(html.contains("method=\"post\""));
        assertTrue(html.contains("action=\"/login\""));
        assertTrue(html.contains("<button type=\"submit\""));
    }

    @Test
    void signUpHasNoRolePickerAndExplainsDriverUpgrade() throws Exception {
        String html = signUpPage();

        assertFalse(html.contains("name=\"role\""), "registration must not accept a role choice");
        assertFalse(html.contains("data-role=\"driver\""), "driver is enabled later from profile");
        assertTrue(html.contains("Start as a rider"));
        assertTrue(html.contains("enable Driver access later from your profile"));
        assertTrue(html.contains("keep all rider features"));
    }
}
