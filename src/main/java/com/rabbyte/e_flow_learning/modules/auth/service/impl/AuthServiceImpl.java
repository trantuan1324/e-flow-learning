package com.rabbyte.e_flow_learning.modules.auth.service.impl;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rabbyte.e_flow_learning.modules.auth.domain.RefreshToken;
import com.rabbyte.e_flow_learning.modules.auth.dto.request.LoginRequest;
import com.rabbyte.e_flow_learning.modules.auth.dto.request.RegisterRequest;
import com.rabbyte.e_flow_learning.modules.auth.dto.response.AuthResponse;
import com.rabbyte.e_flow_learning.modules.auth.dto.response.UserResponse;
import com.rabbyte.e_flow_learning.modules.auth.dto.request.RefreshTokenRequest;
import com.rabbyte.e_flow_learning.modules.auth.mapper.UserMapper;
import com.rabbyte.e_flow_learning.modules.auth.repository.RefreshTokenRepository;
import com.rabbyte.e_flow_learning.modules.auth.service.AuthService;
import com.rabbyte.e_flow_learning.modules.user.constant.Provider;
import com.rabbyte.e_flow_learning.modules.user.constant.Role;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.modules.user.repository.UserRepository;
import com.rabbyte.e_flow_learning.shared.exception.InvalidCredentialsException;
import com.rabbyte.e_flow_learning.shared.exception.ConflictException;
import com.rabbyte.e_flow_learning.shared.exception.ResourceNotFoundException;
import com.rabbyte.e_flow_learning.shared.security.JwtService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    @Value("${jwt.refresh-token.expiration-time}")
    private long refreshTokenExpiration;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.debug("Registering user: {}", request.email());

        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new ConflictException("Email already exists");
        }

        User user = new User();
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setRole(Role.STUDENT);
        user.setProvider(Provider.LOCAL);
        user.setIsActive(true);

        User savedUser = userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(savedUser);
        String refreshTokenStr = jwtService.generateRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(refreshTokenStr);
        refreshToken.setUser(savedUser);
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshTokenExpiration));
        refreshToken.setIsRevoked(false);

        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                refreshTokenStr,
                userMapper.toUserResponse(savedUser)
        );
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        log.debug("Logging in user: {}", request.email());

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new InvalidCredentialsException("Email or password is invalid"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException("Email or password is invalid");
        }

        // Invalidate tất cả refresh token cũ của user
        refreshTokenRepository.revokeAllByUserId(user.getId());

        // Tạo refresh token mới, lưu DB
        String accessToken = jwtService.generateAccessToken(user);
        String refreshTokenStr = jwtService.generateRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(refreshTokenStr);
        refreshToken.setUser(user);
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshTokenExpiration));
        refreshToken.setIsRevoked(false);

        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                refreshTokenStr,
                userMapper.toUserResponse(user)
        );
    }

    @Override
    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        log.debug("Refreshing token");

        RefreshToken refreshTokenEntity = refreshTokenRepository.findByTokenWithLock(request.refreshToken())
                .orElseThrow(() -> new InvalidCredentialsException("Refresh token is invalid or expired"));

        User user = refreshTokenEntity.getUser();

        if (Boolean.TRUE.equals(refreshTokenEntity.getIsRevoked())) {
            // Token reuse detected - revoke all tokens of the user for security!
            log.warn("Security Alert: Refresh token reuse detected for user ID: {}", user.getId());
            refreshTokenRepository.revokeAllByUserId(user.getId());
            throw new InvalidCredentialsException("Refresh token is invalid or expired");
        }

        if (refreshTokenEntity.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidCredentialsException("Refresh token is invalid or expired");
        }

        refreshTokenEntity.setIsRevoked(true);
        refreshTokenRepository.save(refreshTokenEntity);

        String newAccessToken = jwtService.generateAccessToken(user);

        String newRefreshTokenStr = jwtService.generateRefreshToken();
        RefreshToken newRefreshTokenEntity = new RefreshToken();
        newRefreshTokenEntity.setToken(newRefreshTokenStr);
        newRefreshTokenEntity.setUser(user);
        newRefreshTokenEntity.setExpiresAt(Instant.now().plusMillis(refreshTokenExpiration));
        newRefreshTokenEntity.setIsRevoked(false);
        refreshTokenRepository.save(newRefreshTokenEntity);

        return new AuthResponse(
                newAccessToken,
                newRefreshTokenStr,
                userMapper.toUserResponse(user)
        );
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequest request) {
        RefreshToken refreshTokenEntity = refreshTokenRepository.findByTokenWithLock(request.refreshToken())
                .orElseThrow(() -> new InvalidCredentialsException("Refresh is invalid or expires"));

        refreshTokenEntity.setIsRevoked(true);
        refreshTokenRepository.save(refreshTokenEntity);
    }

    @Override
    public UserResponse me(User currentUser) {
        User userEntity = userRepository.findById(currentUser.getId()).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toUserResponse(userEntity);
    }
}
