package project.group1.commutemate.web;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class DashboardClientScriptTest {

    @Test
    void transitRendererConsumesServiceAlertsReturnedByBackend() throws Exception {
        String script = resource("static/js/commutemate.js");

        assertTrue(script.contains("renderTransitAlerts(slot, transit)"));
        assertTrue(script.contains("transit.alertsAvailable"));
        assertTrue(script.contains("transit.alerts"));
        assertTrue(script.contains("transit.apiAvailable !== true && transit.alertsAvailable !== true"));
        assertTrue(script.contains("Service alerts"));
    }

    @Test
    void avatarPreviewRevokesTemporaryObjectUrls() throws Exception {
        String script = resource("static/js/profile.js");

        assertTrue(script.contains("URL.createObjectURL(file)"));
        assertTrue(script.contains("URL.revokeObjectURL(avatarPreviewUrl)"));
        assertTrue(script.contains("pagehide"));
    }

    private String resource(String path) throws Exception {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
