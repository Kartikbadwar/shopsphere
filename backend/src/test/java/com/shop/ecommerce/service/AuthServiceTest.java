package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.entity.*;
import com.shop.ecommerce.exception.*;
import com.shop.ecommerce.repository.*;
import com.shop.ecommerce.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserRepository userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtService jwtService;
    @InjectMocks AuthService service;

    private User user(boolean enabled) {
        User u = new User(); u.setId(1L); u.setEmail("a@x.com"); u.setRole(Role.CUSTOMER); u.setEnabled(enabled);
        return u;
    }

    private void stubJwt() {
        ReflectionTestUtils.setField(service, "refreshExpirationMs", 1000L);
        when(jwtService.generateToken(any())).thenReturn("access");
        when(jwtService.getAccessExpirationMs()).thenReturn(900000L);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("a@x.com")).thenReturn(true);
        assertThrows(ConflictException.class,
                () -> service.register(new RegisterRequest("A", "A@x.com", "password1", null)));
    }

    @Test
    void registerRejectsAdminRole() {
        assertThrows(BadRequestException.class,
                () -> service.register(new RegisterRequest("A", "a@x.com", "password1", Role.ADMIN)));
    }

    @Test
    void refreshUnknownTokenFails() {
        when(refreshTokenRepository.findByToken("t")).thenReturn(Optional.empty());
        assertThrows(BadCredentialsException.class, () -> service.refresh(new RefreshRequest("t")));
    }

    @Test
    void refreshExpiredTokenIsDeleted() {
        RefreshToken rt = new RefreshToken(); rt.setUser(user(true)); rt.setExpiresAt(Instant.now().minusSeconds(5));
        when(refreshTokenRepository.findByToken("t")).thenReturn(Optional.of(rt));
        assertThrows(BadCredentialsException.class, () -> service.refresh(new RefreshRequest("t")));
        verify(refreshTokenRepository).delete(rt);
    }

}
