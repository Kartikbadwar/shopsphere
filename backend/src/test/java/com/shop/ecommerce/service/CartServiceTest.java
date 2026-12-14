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
class CartServiceTest {
    @Mock CartRepository cartRepository;
    @Mock ProductRepository productRepository;
    @Mock UserRepository userRepository;
    @InjectMocks CartService service;

    private Product product(long id, int stock, boolean active) {
        Product p = new Product(); p.setId(id); p.setName("P" + id); p.setPrice(new BigDecimal("10.00"));
        p.setStock(stock); p.setActive(active);
        return p;
    }

    private Cart cartWith(Product p, int qty) {
        Cart c = new Cart();
        CartItem i = new CartItem(); i.setCart(c); i.setProduct(p); i.setQuantity(qty);
        c.getItems().add(i);
        return c;
    }

    @Test
    void addItemMergesExistingLine() {
        Product p = product(1, 5, true);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cartWith(p, 2)));
        when(productRepository.findById(1L)).thenReturn(Optional.of(p));
        when(cartRepository.save(any(Cart.class))).thenAnswer(i -> i.getArgument(0));
        assertEquals(5, service.addItem(1L, new CartItemRequest(1L, 3)).items().get(0).quantity());
    }

    @Test
    void addItemOverStockFails() {
        Product p = product(1, 2, true);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(new Cart()));
        when(productRepository.findById(1L)).thenReturn(Optional.of(p));
        assertThrows(InsufficientStockException.class, () -> service.addItem(1L, new CartItemRequest(1L, 3)));
    }

    @Test
    void addItemInactiveProductNotFound() {
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(new Cart()));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product(1, 5, false)));
        assertThrows(ResourceNotFoundException.class, () -> service.addItem(1L, new CartItemRequest(1L, 1)));
    }

    @Test
    void updateQuantityMissingLineFails() {
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(new Cart()));
        assertThrows(ResourceNotFoundException.class, () -> service.updateQuantity(1L, 1L, 2));
    }

    @Test
    void updateQuantityOverStockFails() {
        Product p = product(1, 3, true);
        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cartWith(p, 1)));
        assertThrows(InsufficientStockException.class, () -> service.updateQuantity(1L, 1L, 4));
    }

}
