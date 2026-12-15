
package com.restro.auth.service;

import com.restro.auth.dto.request.LoginRequest;
import com.restro.auth.dto.request.RegisterRequest;
import com.restro.auth.dto.response.AuthResponse;
import com.restro.auth.entities.User;
import com.restro.auth.entities.UserRole;
import com.restro.auth.repository.UserRepository;
import com.restro.auth.services.AuthService;
import com.restro.auth.services.JwtService;
import com.restro.auth.services.RefreshTokenService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {

        authService = new AuthService(
            userRepository,
            passwordEncoder,
            jwtService,
            refreshTokenService,
            900000L);
            
        user = User.builder()
                .id(UUID.randomUUID())
                .fullName("Test User")
                .email("test@example.com")
                .passwordHash("encoded-password")
                .role(UserRole.CUSTOMER)
                .enabled(true)
                .build();
    }

    private RegisterRequest registerRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Test User");
        request.setEmail("test@example.com");
        request.setPassword("Password@123");
        return request;
    }

    private LoginRequest loginRequest() {
        LoginRequest request = new LoginRequest();
        request.setEmail("test@example.com");
        request.setPassword("Password@123");
        return request;
    }

    private void mockAuthResponseGeneration() {
        when(jwtService.generateAccessToken(
                user.getId(),
                user.getEmail(),
                user.getRole().name()
        )).thenReturn("mock-access-token");

        when(refreshTokenService.createRefreshToken(user))
                .thenReturn("mock-refresh-token");
    }

    @Test
    void registerShouldCreateUserSuccessfully() {
        RegisterRequest request = registerRequest();

        when(userRepository.existsByEmailIgnoreCase(request.getEmail()))
                .thenReturn(false);

        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        mockAuthResponseGeneration();

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals(user.getId(), response.getUserId());
        assertEquals("mock-access-token", response.getAccessToken());
        assertEquals("mock-refresh-token", response.getRefreshToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(900, response.getExpiresIn());
        assertEquals("Test User", response.getFullName());
        assertEquals("test@example.com", response.getEmail());
        assertEquals("CUSTOMER", response.getRole());

        verify(userRepository).save(any(User.class));
        verify(passwordEncoder).encode("Password@123");
        verify(refreshTokenService).createRefreshToken(user);
    }

    @Test
    void registerShouldThrowExceptionWhenEmailAlreadyExists() {
        RegisterRequest request = registerRequest();

        when(userRepository.existsByEmailIgnoreCase(request.getEmail()))
                .thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(request)
        );

        assertEquals("Email is already registered", exception.getMessage());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void loginShouldSucceedWithValidCredentials() {
        LoginRequest request = loginRequest();

        when(userRepository.findByEmailIgnoreCase(request.getEmail()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash()
        )).thenReturn(true);

        mockAuthResponseGeneration();

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals(user.getId(), response.getUserId());
        assertEquals("mock-access-token", response.getAccessToken());
        assertEquals("mock-refresh-token", response.getRefreshToken());
        assertEquals("CUSTOMER", response.getRole());

        verify(jwtService).generateAccessToken(
                user.getId(),
                user.getEmail(),
                user.getRole().name()
        );

        verify(refreshTokenService).createRefreshToken(user);
    }

    @Test
    void loginShouldFailWhenEmailDoesNotExist() {
        LoginRequest request = loginRequest();

        when(userRepository.findByEmailIgnoreCase(request.getEmail()))
                .thenReturn(Optional.empty());

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(passwordEncoder, never()).matches(anyString(), anyString());
        verify(jwtService, never()).generateAccessToken(
                any(UUID.class),
                anyString(),
                anyString()
        );
    }

    @Test
    void loginShouldFailWhenPasswordIsIncorrect() {
        LoginRequest request = loginRequest();

        when(userRepository.findByEmailIgnoreCase(request.getEmail()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash()
        )).thenReturn(false);

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        verify(jwtService, never()).generateAccessToken(
                any(UUID.class),
                anyString(),
                anyString()
        );

        verify(refreshTokenService, never()).createRefreshToken(any(User.class));
    }

    @Test
    void loginShouldFailWhenAccountIsDisabled() {
        user.setEnabled(false);

        LoginRequest request = loginRequest();

        when(userRepository.findByEmailIgnoreCase(request.getEmail()))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash()
        )).thenReturn(true);

        BadCredentialsException exception = assertThrows(
                BadCredentialsException.class,
                () -> authService.login(request)
        );

        assertEquals("Account is disabled", exception.getMessage());

        verify(jwtService, never()).generateAccessToken(
                any(UUID.class),
                anyString(),
                anyString()
        );

        verify(refreshTokenService, never()).createRefreshToken(any(User.class));
    }
}
