package project.group1.commutemate.account;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class ProfileValidationUxTest {

    @Test
    void failedProfileFormScrollsAndFocusesFirstInvalidField() throws Exception {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("static/js/profile.js")) {
            assertNotNull(stream);
            String script = new String(stream.readAllBytes(), StandardCharsets.UTF_8);

            assertTrue(script.contains("[data-profile-error=\"true\"]"));
            assertTrue(script.contains("[aria-invalid=\"true\"]"));
            assertTrue(script.contains("scrollIntoView"));
            assertTrue(script.contains("firstInvalid.focus"));
        }
    }

    @Test
    void profileUsesDashboardButtonContractInsteadOfSeparateProfileButtons() throws Exception {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream("templates/profile.html")) {
            assertNotNull(stream);
            String template = new String(stream.readAllBytes(), StandardCharsets.UTF_8);

            assertFalse(template.contains("profile-button-primary"));
            assertFalse(template.contains("profile-button-secondary"));
            assertTrue(template.contains("bg-primary text-primary-foreground shadow hover:bg-primary/90 h-9 px-4 py-2"));
            assertTrue(template.contains("border border-input bg-background shadow-sm hover:bg-accent hover:text-accent-foreground h-9 px-4 py-2"));
        }
    }
}
