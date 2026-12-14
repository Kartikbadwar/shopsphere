package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.CartItemRequest;
import com.shop.ecommerce.dto.CartResponse;
import com.shop.ecommerce.entity.Cart;
import com.shop.ecommerce.entity.CartItem;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.exception.InsufficientStockException;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CartRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional
    public CartResponse get(Long userId) {
        return CartResponse.from(getOrCreate(userId));
    }

    @Transactional
    public CartResponse addItem(Long userId, CartItemRequest req) {
        Cart cart = getOrCreate(userId);
        Product product = activeProduct(req.productId());
        CartItem item = find(cart, product.getId());
        int newQty = (item == null ? 0 : item.getQuantity()) + req.quantity();
        ensureStock(product, newQty);
        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            cart.getItems().add(item);
        }
        item.setQuantity(newQty);
        return CartResponse.from(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse updateQuantity(Long userId, Long productId, int quantity) {
        Cart cart = getOrCreate(userId);
        CartItem item = find(cart, productId);
        if (item == null) throw new ResourceNotFoundException("Item not in cart");
        ensureStock(item.getProduct(), quantity);
        item.setQuantity(quantity);
        return CartResponse.from(cart);
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long productId) {
        Cart cart = getOrCreate(userId);
        cart.getItems().removeIf(i -> i.getProduct().getId().equals(productId));
        return CartResponse.from(cart);
    }

    @Transactional
    public void clear(Long userId) {
        getOrCreate(userId).getItems().clear();
    }

    private Cart getOrCreate(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            Cart c = new Cart();
            c.setUser(userRepository.getReferenceById(userId));
            return cartRepository.save(c);
        });
    }

    private Product activeProduct(Long id) {
        return productRepository.findById(id).filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    private CartItem find(Cart cart, Long productId) {
        return cart.getItems().stream().filter(i -> i.getProduct().getId().equals(productId)).findFirst().orElse(null);
    }

    private void ensureStock(Product p, int qty) {
        if (qty > p.getStock()) {
            throw new InsufficientStockException("Only " + p.getStock() + " units of '" + p.getName() + "' available");
        }
    }
}
