package project.group1.commutemate.account;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import project.group1.commutemate.ride.Ride;
import project.group1.commutemate.ride.RideRepository;
import project.group1.commutemate.riderequest.RideRequest;
import project.group1.commutemate.riderequest.RideRequestRepository;

@WebMvcTest(controllers = MemberAvatarController.class)
@AutoConfigureMockMvc(addFilters = false)
class MemberAvatarControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RideRepository rideRepository;

    @MockitoBean
    private RideRequestRepository rideRequestRepository;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private UserAvatarRepository avatarRepository;

    @Test
    void driverAvatarIsVisibleThroughRideContext() throws Exception {
        Ride ride = mock(Ride.class);
        User driver = mock(User.class);
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47};

        when(ride.getDriverEmail()).thenReturn("driver@sfu.ca");
        when(rideRepository.findById(17L)).thenReturn(Optional.of(ride));
        when(userRepository.findByEmailIgnoreCase("driver@sfu.ca")).thenReturn(Optional.of(driver));
        when(driver.getId()).thenReturn(9L);
        when(avatarRepository.findById(9L)).thenReturn(Optional.of(new UserAvatar(9L, png, "image/png")));

        mockMvc.perform(get("/rides/17/driver-avatar"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(png))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));
    }

    @Test
    void riderAvatarIsVisibleThroughRequestContext() throws Exception {
        RideRequest request = mock(RideRequest.class);
        Ride ride = mock(Ride.class);
        User rider = mock(User.class);
        byte[] jpeg = new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff};

        when(request.getRiderEmail()).thenReturn("rider@sfu.ca");
        when(request.getRide()).thenReturn(ride);
        when(ride.getDriverEmail()).thenReturn("driver@sfu.ca");
        when(rideRequestRepository.findByIdWithRide(44L)).thenReturn(Optional.of(request));
        when(userRepository.findByEmailIgnoreCase("rider@sfu.ca")).thenReturn(Optional.of(rider));
        when(rider.getId()).thenReturn(12L);
        when(avatarRepository.findById(12L)).thenReturn(Optional.of(new UserAvatar(12L, jpeg, "image/jpeg")));

        mockMvc.perform(get("/ride-requests/44/rider-avatar")
                        .principal(new UsernamePasswordAuthenticationToken("driver@sfu.ca", "n/a")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(jpeg));
    }

    @Test
    void unrelatedMemberCannotEnumerateRiderRequestAvatars() throws Exception {
        RideRequest request = mock(RideRequest.class);
        Ride ride = mock(Ride.class);

        when(request.getRiderEmail()).thenReturn("rider@sfu.ca");
        when(request.getRide()).thenReturn(ride);
        when(ride.getDriverEmail()).thenReturn("driver@sfu.ca");
        when(rideRequestRepository.findByIdWithRide(44L)).thenReturn(Optional.of(request));

        mockMvc.perform(get("/ride-requests/44/rider-avatar")
                        .principal(new UsernamePasswordAuthenticationToken("stranger@sfu.ca", "n/a")))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingAvatarReturns404SoInitialsFallbackCanRemainVisible() throws Exception {
        Ride ride = mock(Ride.class);
        User driver = mock(User.class);

        when(ride.getDriverEmail()).thenReturn("driver@sfu.ca");
        when(rideRepository.findById(17L)).thenReturn(Optional.of(ride));
        when(userRepository.findByEmailIgnoreCase("driver@sfu.ca")).thenReturn(Optional.of(driver));
        when(driver.getId()).thenReturn(9L);
        when(avatarRepository.findById(9L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/rides/17/driver-avatar"))
                .andExpect(status().isNotFound());
    }
}
