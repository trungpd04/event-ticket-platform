package com.trungpd.eventticketplatform.identity.security;

import com.trungpd.eventticketplatform.identity.entity.Role;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.entity.UserStatus;
import com.trungpd.eventticketplatform.identity.repository.UserRepository;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtFilterStatusTest {

    @Mock private JwtUtil jwtUtil;
    @Mock private UserRepository userRepository;
    @Mock private FilterChain filterChain;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bannedUser_shouldNotBeAuthenticatedWithStillValidToken() throws Exception {
        User user = user(UserStatus.BANNED, Role.CUSTOMER);
        stubValidToken(user);

        executeFilter();

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void activeUser_shouldUseCurrentDatabaseRoles() throws Exception {
        User user = user(UserStatus.ACTIVE, Role.ADMIN);
        stubValidToken(user);

        executeFilter();

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertEquals(42L, authentication.getPrincipal());
        assertEquals("ROLE_ADMIN", authentication.getAuthorities().iterator().next().getAuthority());
    }

    private void executeFilter() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new JwtFilter(jwtUtil, userRepository).doFilter(request, response, filterChain);
        verify(filterChain).doFilter(request, response);
    }

    private void stubValidToken(User user) {
        when(jwtUtil.isTokenValid("token")).thenReturn(true);
        when(jwtUtil.isAccessToken("token")).thenReturn(true);
        when(jwtUtil.extractSubject("token")).thenReturn(42L);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
    }

    private User user(UserStatus status, Role role) {
        User user = new User();
        user.setId(42L);
        user.setStatus(status);
        user.setRoles(Set.of(role));
        return user;
    }
}
