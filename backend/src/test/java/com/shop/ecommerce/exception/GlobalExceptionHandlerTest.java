package com.shop.ecommerce.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler h = new GlobalExceptionHandler();

    @Test void notFound() { assertEquals(404, h.notFound(new ResourceNotFoundException("x")).getStatus()); }
    @Test void badRequest() { assertEquals(400, h.badRequest(new BadRequestException("x")).getStatus()); }
    @Test void conflict() { assertEquals(409, h.conflict(new ConflictException("x")).getStatus()); }
    @Test void unreadable() { assertEquals("Malformed request", h.unreadable(new RuntimeException()).getDetail()); }
    @Test void tooLarge() { assertEquals(413, h.tooLarge(new MaxUploadSizeExceededException(1L)).getStatus()); }
    @Test void unauthorized() { assertEquals(401, h.unauthorized(new BadCredentialsException("x")).getStatus()); }
    @Test void forbidden() { assertEquals(403, h.forbidden(new AccessDeniedException("x")).getStatus()); }
    @Test void integrity() { assertEquals(409, h.integrity(new DataIntegrityViolationException("x")).getStatus()); }

    @Test
    void unexpected() {
        ProblemDetail p = h.unexpected(new RuntimeException("boom"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), p.getStatus());
        assertNotNull(p.getProperties().get("timestamp"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void validationListsFieldErrors() {
        BindingResult br = mock(BindingResult.class);
        when(br.getFieldErrors()).thenReturn(List.of(new FieldError("req", "email", "must be valid")));
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(br);
        ProblemDetail p = h.validation(ex);
        assertEquals(400, p.getStatus());
        assertEquals("must be valid", ((Map<String, String>) p.getProperties().get("errors")).get("email"));
    }
}
