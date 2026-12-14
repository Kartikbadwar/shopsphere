package com.shop.ecommerce.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Plain page wrapper for non-cached responses. */
public record OrderPage<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    public static <E, T> OrderPage<T> from(Page<E> page, Function<E, T> mapper) {
        return new OrderPage<>(page.getContent().stream().map(mapper).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
