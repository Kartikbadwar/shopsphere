package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.AuthResponse;
import com.shop.ecommerce.dto.ChangePasswordRequest;
import com.shop.ecommerce.dto.ProfileResponse;
import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthService authService;
    @InjectMocks AccountService accountService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Old Name");
        user.setEmail("a@b.com");
        user.setRole(Role.CUSTOMER);
        user.setPassword("HASH_OLD");
    }

    @Test
    void changePasswordRequiresTheCurrentPassword() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "HASH_OLD")).thenReturn(false);

        assertThrows(BadRequestException.class,
                () -> accountService.changePassword(1L, new ChangePasswordRequest("wrong", "NewPassw0rd")));
        assertEquals("HASH_OLD", user.getPassword());
    }

    @Test
    void newPasswordMustDiffer() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Same1234", "HASH_OLD")).thenReturn(true);

        assertThrows(BadRequestException.class,
                () -> accountService.changePassword(1L, new ChangePasswordRequest("Same1234", "Same1234")));
    }

    @Test
    void changePasswordHashesStoresAndReturnsFreshTokens() {
        AuthResponse tokens = new AuthResponse("access", "refresh", "Bearer", 900000L, "a@b.com", "CUSTOMER");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassw0rd", "HASH_OLD")).thenReturn(true);
        when(passwordEncoder.encode("NewPassw0rd")).thenReturn("HASH_NEW");
        when(authService.issueTokens(user)).thenReturn(tokens);

        AuthResponse res = accountService.changePassword(1L, new ChangePasswordRequest("OldPassw0rd", "NewPassw0rd"));

        assertEquals("HASH_NEW", user.getPassword());
        assertSame(tokens, res);
    }
}
