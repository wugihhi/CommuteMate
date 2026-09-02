package project.group1.commutemate.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    UserRepository userRepository;

    @Test
    void riderGetsOnlyBaseRiderAuthority() {
        User user = user(Role.RIDER);
        when(userRepository.findByEmailIgnoreCase("member@sfu.ca")).thenReturn(Optional.of(user));

        UserDetails details = new CustomUserDetailsService(userRepository).loadUserByUsername("member@sfu.ca");

        assertEquals(Set.of("ROLE_RIDER"), authorities(details));
    }

    @Test
    void driverKeepsRiderAuthorityAndAlsoGetsDriverAuthority() {
        User user = user(Role.DRIVER);
        when(userRepository.findByEmailIgnoreCase("member@sfu.ca")).thenReturn(Optional.of(user));

        UserDetails details = new CustomUserDetailsService(userRepository).loadUserByUsername("member@sfu.ca");

        Set<String> authorities = authorities(details);
        assertEquals(Set.of("ROLE_RIDER", "ROLE_DRIVER"), authorities);
        assertTrue(authorities.contains("ROLE_RIDER"));
    }

    private User user(Role role) {
        User user = new User();
        user.setEmail("member@sfu.ca");
        user.setPassword("encoded");
        user.setFullName("Test Member");
        user.setRole(role);
        return user;
    }

    private Set<String> authorities(UserDetails details) {
        return details.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }
}
