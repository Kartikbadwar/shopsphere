package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.ProductResponse;
import com.shop.ecommerce.entity.Category;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.entity.WishlistItem;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import com.shop.ecommerce.repository.WishlistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WishlistServiceTest {

    @Mock WishlistRepository wishlistRepository;
    @Mock ProductRepository productRepository;
    @Mock UserRepository userRepository;
    @InjectMocks WishlistService wishlistService;

    private Product product;

    @BeforeEach
    void setUp() {
        Category category = new Category();
        category.setId(1L);
        category.setName("Books");
        User seller = new User();
        seller.setId(2L);
        product = new Product();
        product.setId(10L);
        product.setName("Clean Code");
        product.setPrice(new BigDecimal("899.00"));
        product.setActive(true);
        product.setCategory(category);
        product.setSeller(seller);
    }

    @Test
    void addingTwiceDoesNothingTheSecondTime() {
        when(wishlistRepository.findByUserIdAndProductId(1L, 10L)).thenReturn(Optional.of(new WishlistItem()));

        wishlistService.add(1L, 10L);

        verify(wishlistRepository, never()).save(any());
    }

    @Test
    void cannotWishlistAnInactiveProduct() {
        product.setActive(false);
        when(wishlistRepository.findByUserIdAndProductId(1L, 10L)).thenReturn(Optional.empty());
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        assertThrows(ResourceNotFoundException.class, () -> wishlistService.add(1L, 10L));
    }

    @Test
    void listSkipsProductsThatWereRemovedFromTheShop() {
        Product gone = new Product();
        gone.setId(11L);
        gone.setActive(false);
        WishlistItem a = new WishlistItem();
        a.setProduct(product);
        WishlistItem b = new WishlistItem();
        b.setProduct(gone);
        when(wishlistRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(a, b));

        List<ProductResponse> list = wishlistService.list(1L);

        assertEquals(1, list.size());
        assertEquals("Clean Code", list.get(0).name());
    }
}
