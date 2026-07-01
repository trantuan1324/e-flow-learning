package com.rabbyte.e_flow_learning.modules.auth.service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.rabbyte.e_flow_learning.modules.auth.domain.RefreshToken;
import com.rabbyte.e_flow_learning.modules.auth.dto.request.LoginRequest;
import com.rabbyte.e_flow_learning.modules.auth.dto.request.RegisterRequest;
import com.rabbyte.e_flow_learning.modules.auth.dto.request.RefreshTokenRequest;
import com.rabbyte.e_flow_learning.modules.auth.dto.response.AuthResponse;
import com.rabbyte.e_flow_learning.modules.auth.dto.response.UserResponse;
import com.rabbyte.e_flow_learning.modules.auth.mapper.UserMapper;
import com.rabbyte.e_flow_learning.modules.auth.repository.RefreshTokenRepository;
import com.rabbyte.e_flow_learning.modules.auth.service.impl.AuthServiceImpl;
import com.rabbyte.e_flow_learning.modules.user.constant.Provider;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.modules.user.repository.UserRepository;
import com.rabbyte.e_flow_learning.shared.exception.InvalidCredentialsException;
import com.rabbyte.e_flow_learning.shared.exception.ConflictException;
import com.rabbyte.e_flow_learning.shared.exception.ResourceNotFoundException;
import com.rabbyte.e_flow_learning.shared.security.JwtService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthServiceImpl authService;

    private final long testExpiration = 1209600000L; // 14 days

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshTokenExpiration", testExpiration);
    }

    @Test
    void shouldRegisterSuccessfully() {
        // Given
        RegisterRequest request = new RegisterRequest("test@example.com", "password123", "John", "Doe");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(request.email());
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setRole(Role.STUDENT);
        user.setProvider(Provider.LOCAL);

        when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty());
        when(passwordEncoder.encode(request.password())).thenReturn("hashedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(jwtService.generateAccessToken(user)).thenReturn("accessToken");
        when(jwtService.generateRefreshToken()).thenReturn("refreshToken");
        when(userMapper.toUserResponse(user)).thenReturn(new UserResponse(
                user.getId().toString(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                null,
                user.getRole().name()
        ));

        // When
        AuthResponse response = authService.register(request);

        // Then
        assertNotNull(response);
        assertEquals("accessToken", response.accessToken());
        assertEquals("refreshToken", response.refreshToken());
        assertEquals("test@example.com", response.user().email());
        assertEquals("STUDENT", response.user().role());
        assertEquals("John", response.user().firstName());
        assertEquals("Doe", response.user().lastName());

        verify(userRepository).save(any(User.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void shouldThrowConflictExceptionWhenRegisteringExistingEmail() {
        // Given
        RegisterRequest request = new RegisterRequest("test@example.com", "password123", "John", "Doe");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(new User()));

        // When & Then
        assertThrows(ConflictException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldLoginSuccessfully() {
        // Given
        LoginRequest request = new LoginRequest("test@example.com", "password123");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(request.email());
        user.setPassword("hashedPassword");
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setRole(Role.STUDENT);

        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.password(), user.getPassword())).thenReturn(true);
        when(jwtService.generateAccessToken(user)).thenReturn("accessToken");
        when(jwtService.generateRefreshToken()).thenReturn("refreshToken");
        when(userMapper.toUserResponse(user)).thenReturn(new UserResponse(
                user.getId().toString(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                null,
                user.getRole().name()
        ));

        // When
        AuthResponse response = authService.login(request);

        // Then
        assertNotNull(response);
        assertEquals("accessToken", response.accessToken());
        assertEquals("refreshToken", response.refreshToken());
        assertEquals("test@example.com", response.user().email());

        verify(refreshTokenRepository).revokeAllByUserId(user.getId());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void shouldThrowInvalidCredentialsExceptionWhenEmailDoesNotExistOnLogin() {
        // Given
        LoginRequest request = new LoginRequest("test@example.com", "password123");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty());

        // When & Then
        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
    }

    @Test
    void shouldThrowInvalidCredentialsExceptionWhenPasswordIncorrectOnLogin() {
        // Given
        LoginRequest request = new LoginRequest("test@example.com", "password123");
        User user = new User();
        user.setEmail(request.email());
        user.setPassword("hashedPassword");
        when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.password(), user.getPassword())).thenReturn(false);

        // When & Then
        assertThrows(InvalidCredentialsException.class, () -> authService.login(request));
        verify(refreshTokenRepository, never()).revokeAllByUserId(any(UUID.class));
    }

    @Test
    void shouldRefreshSuccessfully() {
        // Given
        RefreshTokenRequest request = new RefreshTokenRequest("valid-refresh-token");
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setRole(Role.STUDENT);

        RefreshToken oldToken = new RefreshToken();
        oldToken.setToken("valid-refresh-token");
        oldToken.setUser(user);
        oldToken.setExpiresAt(Instant.now().plusSeconds(1000));
        oldToken.setIsRevoked(false);

        when(refreshTokenRepository.findByTokenWithLock("valid-refresh-token")).thenReturn(Optional.of(oldToken));
        when(jwtService.generateAccessToken(user)).thenReturn("newAccessToken");
        when(jwtService.generateRefreshToken()).thenReturn("newRefreshToken");
        when(userMapper.toUserResponse(user)).thenReturn(new UserResponse(
                user.getId().toString(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                null,
                user.getRole().name()
        ));

        // When
        AuthResponse response = authService.refresh(request);

        // Then
        assertNotNull(response);
        assertEquals("newAccessToken", response.accessToken());
        assertEquals("newRefreshToken", response.refreshToken());
        assertTrue(oldToken.getIsRevoked()); // The old token must be revoked!

        verify(refreshTokenRepository).save(oldToken);
        verify(refreshTokenRepository).save(argThat(t -> "newRefreshToken".equals(t.getToken())));
    }

    @Test
    void shouldThrowInvalidCredentialsExceptionWhenRefreshTokenIsNull() {
        // Given
        RefreshTokenRequest request = new RefreshTokenRequest(null);

        // When & Then
        assertThrows(InvalidCredentialsException.class, () -> authService.refresh(request));
    }

    @Test
    void shouldThrowInvalidCredentialsExceptionWhenRefreshTokenNotFound() {
        // Given
        RefreshTokenRequest request = new RefreshTokenRequest("not-found");
        when(refreshTokenRepository.findByTokenWithLock("not-found")).thenReturn(Optional.empty());

        // When & Then
        assertThrows(InvalidCredentialsException.class, () -> authService.refresh(request));
    }

    @Test
    void shouldThrowInvalidCredentialsExceptionWhenRefreshTokenRevoked() {
        // Given
        RefreshTokenRequest request = new RefreshTokenRequest("revoked-token");
        RefreshToken token = new RefreshToken();
        token.setIsRevoked(true);
        token.setExpiresAt(Instant.now().plusSeconds(1000));
        
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        token.setUser(user);

        when(refreshTokenRepository.findByTokenWithLock("revoked-token")).thenReturn(Optional.of(token));

        // When & Then
        assertThrows(InvalidCredentialsException.class, () -> authService.refresh(request));
        verify(refreshTokenRepository).revokeAllByUserId(user.getId());
    }

    @Test
    void shouldThrowInvalidCredentialsExceptionWhenRefreshTokenExpired() {
        // Given
        RefreshTokenRequest request = new RefreshTokenRequest("expired-token");
        RefreshToken token = new RefreshToken();
        token.setIsRevoked(false);
        token.setExpiresAt(Instant.now().minusSeconds(10)); // expired

        when(refreshTokenRepository.findByTokenWithLock("expired-token")).thenReturn(Optional.of(token));

        // When & Then
        assertThrows(InvalidCredentialsException.class, () -> authService.refresh(request));
    }

    @Test
    void shouldLogoutSuccessfully() {
        // Given
        RefreshTokenRequest request = new RefreshTokenRequest("active-token");
        RefreshToken token = new RefreshToken();
        token.setToken("active-token");
        token.setIsRevoked(false);

        when(refreshTokenRepository.findByTokenWithLock("active-token")).thenReturn(Optional.of(token));

        // When
        authService.logout(request);

        // Then
        assertTrue(token.getIsRevoked());
        verify(refreshTokenRepository).save(token);
    }

    @Test
    void shouldThrowInvalidCredentialsExceptionOnLogoutWhenTokenNotFound() {
        // Given
        RefreshTokenRequest request = new RefreshTokenRequest("not-found");
        when(refreshTokenRepository.findByTokenWithLock("not-found")).thenReturn(Optional.empty());

        // When & Then
        assertThrows(InvalidCredentialsException.class, () -> authService.logout(request));
    }

    @Test
    void shouldReturnUserResponseOnMe() {
        // Given
        User currentUser = new User();
        currentUser.setId(UUID.randomUUID());
        currentUser.setEmail("user@example.com");
        currentUser.setFirstName("John");
        currentUser.setLastName("Doe");
        currentUser.setRole(Role.STUDENT);

        UserResponse expectedResponse = new UserResponse(
                currentUser.getId().toString(),
                currentUser.getEmail(),
                currentUser.getFirstName(),
                currentUser.getLastName(),
                null,
                currentUser.getRole().name()
        );

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(currentUser));
        when(userMapper.toUserResponse(currentUser)).thenReturn(expectedResponse);

        // When
        UserResponse response = authService.me(currentUser);

        // Then
        assertNotNull(response);
        assertEquals(expectedResponse.id(), response.id());
        assertEquals(expectedResponse.email(), response.email());
        assertEquals(expectedResponse.firstName(), response.firstName());
        assertEquals(expectedResponse.lastName(), response.lastName());
        assertEquals(expectedResponse.role(), response.role());
        verify(userRepository).findById(currentUser.getId());
        verify(userMapper).toUserResponse(currentUser);
    }

    @Test
    void shouldThrowResourceNotFoundExceptionOnMeWhenUserNotFound() {
        // Given
        User currentUser = new User();
        currentUser.setId(UUID.randomUUID());

        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> authService.me(currentUser));
        verify(userRepository).findById(currentUser.getId());
        verifyNoInteractions(userMapper);
    }
}
