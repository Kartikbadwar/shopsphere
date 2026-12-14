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
class UserAdminServiceTest {
    @Mock UserRepository repo;
    @InjectMocks UserAdminService service;

    private User user(Role role) {
        User u = new User(); u.setId(1L); u.setName("N"); u.setEmail("n@x.com"); u.setRole(role);
        return u;
    }

    @Test
    void setEnabledDisablesCustomer() {
        User u = user(Role.CUSTOMER);
        when(repo.findById(1L)).thenReturn(Optional.of(u));
        assertFalse(service.setEnabled(1L, false).enabled());
    }

    @Test
    void cannotDisableAdmin() {
        when(repo.findById(1L)).thenReturn(Optional.of(user(Role.ADMIN)));
        assertThrows(BadRequestException.class, () -> service.setEnabled(1L, false));
    }

    @Test
    void unknownUserThrows() {
        when(repo.findById(7L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.setEnabled(7L, true));
    }
}
