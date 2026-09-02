package project.group1.commutemate.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import project.group1.commutemate.account.CurrentUserService;
import project.group1.commutemate.account.Profile;
import project.group1.commutemate.account.Role;
import project.group1.commutemate.transit.BusArrival;
import project.group1.commutemate.transit.CampusDepartures;
import project.group1.commutemate.transit.ServiceAlert;
import project.group1.commutemate.transit.TransitInfo;
import project.group1.commutemate.transit.TransitService;
import project.group1.commutemate.weather.Weather;
import project.group1.commutemate.weather.WeatherService;

/** Contract tests for the non-blocking dashboard third-party data flow. */
@SpringBootTest
@AutoConfigureMockMvc
class DashboardTransitViewTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransitService transitService;

    @MockitoBean
    private WeatherService weatherService;

    @MockitoBean
    private CurrentUserService currentUserService;

    @BeforeEach
    void signInAsRider() {
        when(currentUserService.currentProfile())
                .thenReturn(Optional.of(new Profile("rider@sfu.ca", "Demo Rider", Role.RIDER, 0, 0)));
    }

    @Test
    void dashboardRendersSkeletonsWithoutWaitingForThirdPartyServices() throws Exception {
        mockMvc.perform(get("/dashboard/rider").with(user("rider@sfu.ca").roles("RIDER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-dashboard-weather")))
                .andExpect(content().string(containsString("data-dashboard-transit")))
                .andExpect(content().string(containsString("external-data-skeleton")))
                .andExpect(content().string(containsString("Loading live transit information")));

        verifyNoInteractions(transitService, weatherService);
        verify(currentUserService, times(1)).currentProfile();
    }

    @Test
    void transitEndpointReturnsDataForClientSideRendering() throws Exception {
        when(transitService.getTransitInfo()).thenReturn(new TransitInfo(
                true,
                List.of(new CampusDepartures("SFU Burnaby",
                        List.of(new BusArrival("145", "Production Way", 7, "9:07pm")))),
                true,
                List.of(new ServiceAlert("145 detour", "Use Bay 3 until 10 PM."))));

        mockMvc.perform(get("/api/dashboard/transit")
                        .with(user("rider@sfu.ca").roles("RIDER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apiAvailable").value(true))
                .andExpect(jsonPath("$.campuses[0].campus").value("SFU Burnaby"))
                .andExpect(jsonPath("$.campuses[0].arrivals[0].routeNo").value("145"))
                .andExpect(jsonPath("$.campuses[0].arrivals[0].minutesUntil").value(7))
                .andExpect(jsonPath("$.alertsAvailable").value(true))
                .andExpect(jsonPath("$.alerts[0].title").value("145 detour"));
    }

    @Test
    void weatherEndpointReturnsStableAvailabilityEnvelope() throws Exception {
        when(weatherService.getCurrentWeather())
                .thenReturn(Optional.of(new Weather(12.5, "Rain", 8.0, "E")));

        mockMvc.perform(get("/api/dashboard/weather")
                        .with(user("rider@sfu.ca").roles("RIDER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.weather.temperature").value(12.5))
                .andExpect(jsonPath("$.weather.condition").value("Rain"));
    }

    @Test
    void weatherEndpointKeepsHttp200WhenProviderIsUnavailable() throws Exception {
        when(weatherService.getCurrentWeather()).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/dashboard/weather")
                        .with(user("rider@sfu.ca").roles("RIDER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.weather").value(nullValue()));
    }
}
