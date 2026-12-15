
package com.restro.auth.service;

import com.restro.auth.entities.User;
import com.restro.auth.entities.UserRole;
import com.restro.auth.services.JwtService;

import io.jsonwebtoken.Claims;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private User user;

    private static final String SECRET =
            "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTA=";

    private static final long ACCESS_EXPIRATION_MS = 900000L;

    @BeforeEach
    void setUp() {

        jwtService = new JwtService(
                SECRET,
                ACCESS_EXPIRATION_MS
        );

        user = User.builder()
                .id(UUID.randomUUID())
                .fullName("JWT Test User")
                .email("jwt@example.com")
                .role(UserRole.CUSTOMER)
                .enabled(true)
                .build();
    }

    private String generateToken() {
        return jwtService.generateAccessToken(
                user.getId(),
                user.getEmail(),
                user.getRole().name()
        );
    }

    @Test
    void generateAccessTokenShouldContainCorrectClaims() {

        String token = generateToken();

        assertNotNull(token);
        assertFalse(token.isBlank());

        Claims claims = jwtService.extractClaims(token);

        assertEquals(
                user.getId().toString(),
                claims.getSubject()
        );

        assertEquals(
                user.getEmail(),
                claims.get("email", String.class)
        );

        assertEquals(
                "ACCESS",
                claims.get("tokenType", String.class)
        );

        assertEquals(
                "CUSTOMER",
                claims.get("role", String.class)
        );
    }

    @Test
    void generatedTokenShouldHaveExpiration() {

        String token = generateToken();

        Claims claims = jwtService.extractClaims(token);

        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiration());

        assertTrue(
                claims.getExpiration().after(claims.getIssuedAt())
        );

        assertEquals(
                ACCESS_EXPIRATION_MS,
                claims.getExpiration().getTime()
                        - claims.getIssuedAt().getTime()
        );
    }

    @Test
    void extractClaimsShouldRejectMalformedToken() {

        assertThrows(
                RuntimeException.class,
                () -> jwtService.extractClaims("invalid-token")
        );
    }

    @Test
    void extractClaimsShouldRejectTokenSignedWithDifferentSecret() {

        String token = generateToken();

        String differentSecret =
                "YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXphYmNkZWZnaGlqa2xtbm9wcXJzdHV2dw==";

        JwtService anotherJwtService = new JwtService(
                differentSecret,
                ACCESS_EXPIRATION_MS
        );

        assertThrows(
                RuntimeException.class,
                () -> anotherJwtService.extractClaims(token)
        );
    }

    @Test
    void isAccessTokenValidShouldReturnTrueForValidAccessToken() {

        String token = generateToken();

        assertTrue(jwtService.isAccessTokenValid(token));
    }

    @Test
    void isAccessTokenValidShouldReturnFalseForMalformedToken() {

        assertFalse(
                jwtService.isAccessTokenValid("invalid-token")
        );
    }
}
