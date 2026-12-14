package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.ProductResponse;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.entity.WishlistItem;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import com.shop.ecommerce.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ProductResponse> list(Long userId) {
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(WishlistItem::getProduct)
                .filter(Product::isActive)
                .map(ProductResponse::from)
                .toList();
    }

    /** Adding the same product twice is fine (idempotent). */
    @Transactional
    public void add(Long userId, Long productId) {
        if (wishlistRepository.findByUserIdAndProductId(userId, productId).isPresent()) {
            return;
        }
        Product product = productRepository.findById(productId).filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        WishlistItem item = new WishlistItem();
        item.setUser(userRepository.getReferenceById(userId));
        item.setProduct(product);
        wishlistRepository.save(item);
    }

    @Transactional
    public void remove(Long userId, Long productId) {
        wishlistRepository.deleteByUserIdAndProductId(userId, productId);
    }
}
