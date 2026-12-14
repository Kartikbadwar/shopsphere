package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.ProductRequest;
import com.shop.ecommerce.dto.ProductResponse;
import com.shop.ecommerce.entity.Category;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CategoryRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock ProductRepository productRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock UserRepository userRepository;
    @InjectMocks ProductService productService;

    private Category category;
    private User seller;
    private Product product;
    private ProductRequest request;

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setId(1L);
        category.setName("Electronics");
        seller = new User();
        seller.setId(7L);
        product = new Product();
        product.setId(10L);
        product.setName("Phone");
        product.setPrice(new BigDecimal("99.99"));
        product.setStock(5);
        product.setCategory(category);
        product.setSeller(seller);
        request = new ProductRequest("Phone X", "desc", new BigDecimal("120.00"), 20, 1L, null);
    }

    @Test
    void getHidesInactiveProduct() {
        product.setActive(false);
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        assertThrows(ResourceNotFoundException.class, () -> productService.get(10L));
    }

    @Test
    void sellerCannotEditSomeoneElsesProduct() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        assertThrows(AccessDeniedException.class, () -> productService.update(10L, request, 8L, false));
    }

    @Test
    void deleteIsSoftDelete() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        productService.delete(10L, 7L, false);
        assertFalse(product.isActive());
        verify(productRepository, never()).delete(any());
    }
}
