package com.rabbyte.e_flow_learning.shared.security;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;

import io.jsonwebtoken.Claims;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private final String testSecret = "As28ciLqFgPd8fvNXPqdL1T44cv5gqqKxSVaHRncbJNfDvbRArE1DXlRBZkFvIxX9ZS1Rb6C1LA3ychRU+hDrg==";
    private final long testExpiration = 900000; // 15 mins

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", testSecret);
        ReflectionTestUtils.setField(jwtService, "accessTokenExpiration", testExpiration);
        ReflectionTestUtils.invokeMethod(jwtService, "init");
    }

    @Test
    void shouldGenerateAccessTokenWithCorrectClaims() {
        // Given
        User user = new User();
        UUID userId = UUID.randomUUID();
        user.setId(userId);
        user.setEmail("user@example.com");
        user.setRole(Role.STUDENT);

        // When
        String token = jwtService.generateAccessToken(user);

        // Then
        assertNotNull(token);
        assertTrue(jwtService.isTokenValid(token));

        Claims claims = jwtService.extractAllClaims(token);
        assertEquals("user@example.com", claims.getSubject());
        assertEquals(userId.toString(), claims.get("id", String.class));
        assertEquals(Role.STUDENT.name(), claims.get("role", String.class));
        assertNotNull(claims.getExpiration());
        assertNotNull(claims.getIssuedAt());
    }

    @Test
    void shouldGenerateRefreshToken() {
        // When
        String token1 = jwtService.generateRefreshToken();
        String token2 = jwtService.generateRefreshToken();

        // Then
        assertNotNull(token1);
        assertNotNull(token2);
        assertNotEquals(token1, token2);
        // Refresh token is a UUID, so it should not be valid for jwt service parser
        assertFalse(jwtService.isTokenValid(token1));
    }

    @Test
    void shouldReturnFalseForInvalidToken() {
        // When & Then
        assertFalse(jwtService.isTokenValid("invalid.token.here"));
    }

    @Test
    void shouldReturnFalseForExpiredToken() {
        // Given
        ReflectionTestUtils.setField(jwtService, "accessTokenExpiration", -1000L); // negative expiration to simulate instant expiration
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setRole(Role.STUDENT);

        // When
        String token = jwtService.generateAccessToken(user);

        // Then
        assertNotNull(token);
        assertFalse(jwtService.isTokenValid(token));
    }
}
