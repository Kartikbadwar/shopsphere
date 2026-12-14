package com.shop.ecommerce.dto;

import org.springframework.data.domain.Page;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public record PageResponse<T extends Serializable>(List<T> content, int page, int size,
                                                    long totalElements, int totalPages) implements Serializable {
    public static <E, T extends Serializable> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(new ArrayList<>(page.getContent().stream().map(mapper).toList()),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
