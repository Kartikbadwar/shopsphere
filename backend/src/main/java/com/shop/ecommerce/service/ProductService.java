package com.shop.ecommerce.service;

import com.shop.ecommerce.dto.PageResponse;
import com.shop.ecommerce.dto.ProductRequest;
import com.shop.ecommerce.dto.ProductResponse;
import com.shop.ecommerce.entity.Category;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.exception.ResourceNotFoundException;
import com.shop.ecommerce.repository.CategoryRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final Set<String> SORTABLE = Set.of("name", "price", "createdAt");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    /** Cached in Redis. The key contains every parameter, so each distinct query has its own entry. */
    @Cacheable(value = "productList",
            key = "#q + ':' + #categoryId + ':' + #minPrice + ':' + #maxPrice + ':' + #page + ':' + #size + ':' + #sortBy + ':' + #direction")
    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> search(String q, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice,
                                                int page, int size, String sortBy, String direction) {
        String sortField = SORTABLE.contains(sortBy) ? sortBy : "createdAt";
        Sort sort = Sort.by(Sort.Direction.fromOptionalString(direction).orElse(Sort.Direction.DESC), sortField);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort);
        String query = (q == null || q.isBlank()) ? null : q.trim();
        return PageResponse.from(productRepository.search(query, categoryId, minPrice, maxPrice, pageable),
                ProductResponse::from);
    }

    @Cacheable(value = "product", key = "#id")
    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        Product p = productRepository.findById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        return ProductResponse.from(p);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> mine(Long sellerId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(productRepository.findBySellerId(sellerId, pageable), ProductResponse::from);
    }

    @CacheEvict(value = {"product", "productList"}, allEntries = true)
    @Transactional
    public ProductResponse create(ProductRequest req, Long sellerId) {
        Product p = new Product();
        apply(p, req);
        p.setSeller(userRepository.getReferenceById(sellerId));
        return ProductResponse.from(productRepository.save(p));
    }

    @CacheEvict(value = {"product", "productList"}, allEntries = true)
    @Transactional
    public ProductResponse update(Long id, ProductRequest req, Long userId, boolean admin) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        checkOwner(p, userId, admin);
        apply(p, req);
        return ProductResponse.from(p);
    }

    /** Soft delete so existing orders still reference the product. */
    @CacheEvict(value = {"product", "productList"}, allEntries = true)
    @Transactional
    public void delete(Long id, Long userId, boolean admin) {
        Product p = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        checkOwner(p, userId, admin);
        p.setActive(false);
    }

    private void apply(Product p, ProductRequest req) {
        Category category = categoryRepository.findById(req.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + req.categoryId()));
        p.setName(req.name());
        p.setDescription(req.description());
        p.setPrice(req.price());
        p.setStock(req.stock());
        p.setImageUrl(req.imageUrl() == null || req.imageUrl().isBlank() ? null : req.imageUrl().trim());
        p.setCategory(category);
    }

    private void checkOwner(Product p, Long userId, boolean admin) {
        if (!admin && !p.getSeller().getId().equals(userId)) {
            throw new AccessDeniedException("Not your product");
        }
    }
}
