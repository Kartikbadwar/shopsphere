package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.AuthResponse;
import com.shop.ecommerce.dto.ChangePasswordRequest;
import com.shop.ecommerce.dto.ProfileResponse;
import com.shop.ecommerce.dto.UpdateProfileRequest;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.AccountService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Account")
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping
    public ProfileResponse me(@AuthenticationPrincipal User user) {
        return accountService.get(user.getId());
    }

    @PutMapping
    public ProfileResponse update(@AuthenticationPrincipal User user, @Valid @RequestBody UpdateProfileRequest req) {
        return accountService.updateName(user.getId(), req.name());
    }

    /** Returns new tokens so this browser stays signed in while all other sessions are ended. */
    @PostMapping("/password")
    public AuthResponse changePassword(@AuthenticationPrincipal User user, @Valid @RequestBody ChangePasswordRequest req) {
        return accountService.changePassword(user.getId(), req);
    }
}
