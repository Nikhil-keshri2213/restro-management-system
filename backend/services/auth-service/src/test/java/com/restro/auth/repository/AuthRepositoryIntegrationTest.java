
package com.restro.auth.repository;

import com.restro.auth.entities.RefreshToken;
import com.restro.auth.entities.User;
import com.restro.auth.entities.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
    "restro.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})

@Testcontainers
@Transactional
class AuthRepositoryIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16")
                    .withDatabaseName("auth_test_db")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name",
                postgres::getDriverClassName);
    }

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    void cleanDatabase() {
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    private User createUser(String email) {
        return User.builder()
                .fullName("Integration Test User")
                .email(email)
                .passwordHash("$2a$12$integrationTestHash")
                .role(UserRole.CUSTOMER)
                .enabled(true)
                .build();
    }

    @Test
    void saveUser_ShouldPersistAndGenerateIdAndTimestamps() {
        User user = createUser("persist@example.com");

        User savedUser = userRepository.saveAndFlush(user);

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getUpdatedAt()).isNotNull();

        User retrievedUser = userRepository.findById(savedUser.getId())
                .orElseThrow();

        assertThat(retrievedUser.getEmail())
                .isEqualTo("persist@example.com");
        assertThat(retrievedUser.getFullName())
                .isEqualTo("Integration Test User");
        assertThat(retrievedUser.getRole())
                .isEqualTo(UserRole.CUSTOMER);
        assertThat(retrievedUser.isEnabled()).isTrue();
    }

    @Test
    void findByEmailIgnoreCase_ShouldFindUser_WhenEmailCaseDiffers() {
        userRepository.saveAndFlush(
                createUser("casecheck@example.com"));

        assertThat(userRepository.findByEmailIgnoreCase(
                "CASECHECK@EXAMPLE.COM"))
                .isPresent();
    }

    @Test
    void existsByEmailIgnoreCase_ShouldReturnTrue_WhenEmailExists() {
        userRepository.saveAndFlush(
                createUser("exists@example.com"));

        assertThat(userRepository.existsByEmailIgnoreCase(
                "EXISTS@EXAMPLE.COM"))
                .isTrue();

        assertThat(userRepository.existsByEmailIgnoreCase(
                "missing@example.com"))
                .isFalse();
    }

    @Test
    void saveUser_ShouldRejectDuplicateEmail() {
        userRepository.saveAndFlush(
                createUser("duplicate@example.com"));

        assertThatThrownBy(() ->
                userRepository.saveAndFlush(
                        createUser("duplicate@example.com")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void saveRefreshToken_ShouldPersistAndRetrieveByHash() {
        User user = userRepository.saveAndFlush(
                createUser("tokenuser@example.com"));

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash("a".repeat(64))
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        RefreshToken savedToken =
                refreshTokenRepository.saveAndFlush(refreshToken);

        assertThat(savedToken.getId()).isNotNull();
        assertThat(savedToken.getCreatedAt()).isNotNull();
        assertThat(savedToken.isRevoked()).isFalse();

        RefreshToken retrievedToken =
                refreshTokenRepository.findByTokenHash("a".repeat(64))
                        .orElseThrow();

        assertThat(retrievedToken.getUser().getId())
                .isEqualTo(user.getId());
        assertThat(retrievedToken.getExpiresAt())
                .isAfter(Instant.now());
    }

    @Test
    void saveRefreshToken_ShouldPersistRevocation() {
        User user = userRepository.saveAndFlush(
                createUser("revokeduser@example.com"));

        RefreshToken token = RefreshToken.builder()
                .user(user)
                .tokenHash("b".repeat(64))
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        RefreshToken savedToken =
                refreshTokenRepository.saveAndFlush(token);

        savedToken.setRevoked(true);
        refreshTokenRepository.saveAndFlush(savedToken);

        RefreshToken retrievedToken =
                refreshTokenRepository.findByTokenHash("b".repeat(64))
                        .orElseThrow();

        assertThat(retrievedToken.isRevoked()).isTrue();
    }

    @Test
    void deleteAllByUserId_ShouldDeleteUsersRefreshTokens() {
        User user = userRepository.saveAndFlush(
                createUser("deleteuser@example.com"));

        RefreshToken token = RefreshToken.builder()
                .user(user)
                .tokenHash("c".repeat(64))
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        refreshTokenRepository.saveAndFlush(token);

        refreshTokenRepository.deleteAllByUserId(user.getId());
        refreshTokenRepository.flush();

        assertThat(refreshTokenRepository.findByTokenHash("c".repeat(64)))
                .isEmpty();
    }
}
