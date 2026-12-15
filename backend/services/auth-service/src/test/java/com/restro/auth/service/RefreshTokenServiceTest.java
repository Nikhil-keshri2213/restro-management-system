package com.restro.auth.service;

import com.restro.auth.entities.RefreshToken;
import com.restro.auth.entities.User;
import com.restro.auth.entities.UserRole;
import com.restro.auth.repository.RefreshTokenRepository;
import com.restro.auth.services.RefreshTokenService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final long REFRESH_EXPIRATION_MS = 604800000L;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                REFRESH_EXPIRATION_MS
        );
    }

    private User createUser() {
        return User.builder()
                .id(UUID.randomUUID())
                .fullName("Refresh Test User")
                .email("refresh@example.com")
                .role(UserRole.CUSTOMER)
                .enabled(true)
                .build();
    }

    @Test
    void createRefreshTokenShouldPersistHashedToken() {
        User user = createUser();

        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        String rawToken = refreshTokenService.createRefreshToken(user);

        assertNotNull(rawToken);
        assertFalse(rawToken.isBlank());

        verify(refreshTokenRepository).save(
                argThat(token ->
                        token.getUser().equals(user)
                                && token.getTokenHash() != null
                                && !token.getTokenHash().equals(rawToken)
                                && token.getExpiresAt() != null
                                && !token.isRevoked()
                )
        );
    }

    @Test
    void rotateRefreshTokenShouldRejectUnknownToken() {
        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> refreshTokenService.rotateRefreshToken("unknown-token")
        );

        assertEquals("Invalid refresh token", exception.getMessage());
    }

    @Test
    void rotateRefreshTokenShouldRejectExpiredToken() {
        RefreshToken token = new RefreshToken();

        token.setUser(createUser());
        token.setTokenHash("hashed-token");
        token.setExpiresAt(Instant.now().minusSeconds(60));
        token.setRevoked(false);

        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> refreshTokenService.rotateRefreshToken("raw-token")
        );

        assertEquals("Refresh token has expired", exception.getMessage());
    }

    @Test
    void rotateRefreshTokenShouldRejectRevokedToken() {
        RefreshToken token = new RefreshToken();

        token.setUser(createUser());
        token.setTokenHash("hashed-token");
        token.setExpiresAt(Instant.now().plusSeconds(600));
        token.setRevoked(true);

        when(refreshTokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> refreshTokenService.rotateRefreshToken("raw-token")
        );

        assertEquals("Refresh token has been revoked", exception.getMessage());
    }
}