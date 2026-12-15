
package com.restro.auth.security;

import com.restro.auth.config.JwtAuthenticationFilter;
import com.restro.auth.services.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        jwtAuthenticationFilter = new JwtAuthenticationFilter(jwtService);

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();

        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldAuthenticateUserWithValidAccessToken() throws Exception {
        Claims claims = mock(Claims.class);

        when(jwtService.extractClaims("valid-token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(claims.getSubject()).thenReturn("user-123");
        when(claims.get("email", String.class)).thenReturn("user@test.com");
        when(claims.get("role", String.class)).thenReturn("CUSTOMER");

        request.addHeader("Authorization", "Bearer valid-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        var authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);
        assertEquals("user@test.com", authentication.getPrincipal());
        assertTrue(authentication.isAuthenticated());
        assertEquals("user-123", authentication.getDetails());
        assertTrue(authentication.getAuthorities()
                .stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER")));

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldContinueWithoutAuthenticationWhenAuthorizationHeaderIsMissing()
            throws Exception {

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verifyNoInteractions(jwtService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldIgnoreMalformedBearerHeader() throws Exception {
        request.addHeader("Authorization", "BearerToken invalid-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verifyNoInteractions(jwtService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldRejectRefreshTokenAsAccessToken() throws Exception {
        Claims claims = mock(Claims.class);

        when(jwtService.extractClaims("refresh-token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("REFRESH");

        request.addHeader("Authorization", "Bearer refresh-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verify(filterChain).doFilter(request, response);
        verify(claims, never()).getSubject();
    }

    @Test
    void shouldNotAuthenticateWhenUserIdIsMissing() throws Exception {
        Claims claims = mock(Claims.class);

        when(jwtService.extractClaims("valid-token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(claims.getSubject()).thenReturn(null);

        request.addHeader("Authorization", "Bearer valid-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenEmailIsMissing() throws Exception {
        Claims claims = mock(Claims.class);

        when(jwtService.extractClaims("valid-token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(claims.getSubject()).thenReturn("user-123");
        when(claims.get("email", String.class)).thenReturn(null);

        request.addHeader("Authorization", "Bearer valid-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotAuthenticateWhenRoleIsMissing() throws Exception {
        Claims claims = mock(Claims.class);

        when(jwtService.extractClaims("valid-token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(claims.getSubject()).thenReturn("user-123");
        when(claims.get("email", String.class)).thenReturn("user@test.com");
        when(claims.get("role", String.class)).thenReturn(null);

        request.addHeader("Authorization", "Bearer valid-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldClearSecurityContextWhenTokenIsInvalid() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "old-user", null, java.util.List.of()
                )
        );

        when(jwtService.extractClaims("invalid-token"))
                .thenThrow(new JwtException("Invalid token"));

        request.addHeader("Authorization", "Bearer invalid-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldNotOverwriteExistingAuthentication() throws Exception {
        var existingAuthentication =
                new UsernamePasswordAuthenticationToken(
                        "existing-user",
                        null,
                        java.util.List.of()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(existingAuthentication);

        Claims claims = mock(Claims.class);

        when(jwtService.extractClaims("valid-token")).thenReturn(claims);
        when(claims.get("tokenType", String.class)).thenReturn("ACCESS");
        when(claims.getSubject()).thenReturn("new-user");
        when(claims.get("email", String.class)).thenReturn("new@test.com");
        when(claims.get("role", String.class)).thenReturn("CUSTOMER");

        request.addHeader("Authorization", "Bearer valid-token");

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertSame(
                existingAuthentication,
                SecurityContextHolder.getContext().getAuthentication()
        );

        verify(filterChain).doFilter(request, response);
    }
}
