package com.shop.ecommerce.security;

import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private String secret;
    private User user;

    @BeforeEach
    void setUp() {
        secret = Encoders.BASE64.encode(Jwts.SIG.HS256.key().build().getEncoded());
        user = new User();
        user.setEmail("a@b.com");
        user.setRole(Role.CUSTOMER);
    }

    @Test
    void generatedTokenIsValidAndContainsUsername() {
        JwtService jwt = new JwtService(secret, 60_000);
        String token = jwt.generateToken(user);
        assertEquals("a@b.com", jwt.extractUsername(token));
        assertTrue(jwt.isValid(token, user));
    }

    @Test
    void expiredTokenIsInvalid() {
        JwtService jwt = new JwtService(secret, -1000);
        assertFalse(jwt.isValid(jwt.generateToken(user), user));
    }

    @Test
    void tamperedTokenIsInvalid() {
        JwtService jwt = new JwtService(secret, 60_000);
        String token = jwt.generateToken(user);
        assertFalse(jwt.isValid(token.substring(0, token.length() - 3) + "abc", user));
    }

}
