package com.shop.ecommerce.security;

import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SecurityClassesTest {
    private final JwtService jwt = mock(JwtService.class);
    private final CustomUserDetailsService uds = mock(CustomUserDetailsService.class);
    private final JwtAuthFilter filter = new JwtAuthFilter(jwt, uds);
    private final FilterChain chain = mock(FilterChain.class);

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    private User user(boolean enabled) {
        User u = new User(); u.setEmail("a@x.com"); u.setRole(Role.CUSTOMER); u.setEnabled(enabled);
        return u;
    }

    private MockHttpServletRequest bearer() {
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.addHeader("Authorization", "Bearer tok");
        return r;
    }

    @Test
    void noHeaderContinuesUnauthenticated() throws Exception {
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(any(), any());
    }

    @Test
    void validTokenAuthenticates() throws Exception {
        User u = user(true);
        when(jwt.extractUsername("tok")).thenReturn("a@x.com");
        when(uds.loadUserByUsername("a@x.com")).thenReturn(u);
        when(jwt.isValid("tok", u)).thenReturn(true);
        filter.doFilter(bearer(), new MockHttpServletResponse(), chain);
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(any(), any());
    }

    @Test
    void disabledUserNotAuthenticated() throws Exception {
        when(jwt.extractUsername("tok")).thenReturn("a@x.com");
        when(uds.loadUserByUsername("a@x.com")).thenReturn(user(false));
        filter.doFilter(bearer(), new MockHttpServletResponse(), chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void invalidTokenIsIgnored() throws Exception {
        when(jwt.extractUsername("tok")).thenThrow(new JwtException("bad"));
        filter.doFilter(bearer(), new MockHttpServletResponse(), chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(any(), any());
    }

}
