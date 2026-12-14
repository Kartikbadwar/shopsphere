package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.OrderPage;
import com.shop.ecommerce.dto.UserResponse;
import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.exception.BadRequestException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public OrderPage<UserResponse> list(int page, int size) {
        return OrderPage.from(userRepository.findAll(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100))),
                UserResponse::from);
    }

    @Transactional
    public UserResponse setEnabled(Long id, boolean enabled) {
        User u = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        if (u.getRole() == Role.ADMIN) {
            throw new BadRequestException("Cannot disable an admin");
        }
        u.setEnabled(enabled);
        return UserResponse.from(u);
    }
}
