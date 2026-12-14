package com.shop.ecommerce.controller;

import com.shop.ecommerce.dto.*;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.service.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class SimpleControllersTest {
    private User user() { User u = new User(); u.setId(1L); return u; }

    @Test
    void categoryController() {
        CategoryService s = mock(CategoryService.class);
        when(s.list()).thenReturn(List.of(new CategoryResponse(1L, "Books")));
        when(s.create(any())).thenReturn(new CategoryResponse(2L, "Toys"));
        CategoryController c = new CategoryController(s);
        assertEquals(1, c.list().size());
        assertEquals(201, c.create(new CategoryRequest("Toys")).getStatusCode().value());
        assertEquals(204, c.delete(2L).getStatusCode().value());
        verify(s).delete(2L);
    }

}
