package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.AuthResponse;
import com.shop.ecommerce.dto.ChangePasswordRequest;
import com.shop.ecommerce.dto.ProfileResponse;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** "My account": view profile, rename, change password. */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    @Transactional(readOnly = true)
    public ProfileResponse get(Long userId) {
        return ProfileResponse.from(load(userId));
    }

    @Transactional
    public ProfileResponse updateName(Long userId, String name) {
        User u = load(userId);
        u.setName(name.trim());
        return ProfileResponse.from(u);
    }

    /**
     * Checks the current password, saves the new one and returns fresh tokens.
     * Issuing new tokens also signs the account out of every other device (old refresh tokens are deleted).
     */
    @Transactional
    public AuthResponse changePassword(Long userId, ChangePasswordRequest req) {
        User u = load(userId);
        if (!passwordEncoder.matches(req.currentPassword(), u.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (req.currentPassword().equals(req.newPassword())) {
            throw new BadRequestException("New password must be different from the current one");
        }
        u.setPassword(passwordEncoder.encode(req.newPassword()));
        return authService.issueTokens(u);
    }

    private User load(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }
}
