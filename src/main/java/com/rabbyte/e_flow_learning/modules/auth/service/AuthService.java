package com.rabbyte.e_flow_learning.modules.auth.service;

import com.rabbyte.e_flow_learning.modules.auth.dto.request.LoginRequest;
import com.rabbyte.e_flow_learning.modules.auth.dto.request.RegisterRequest;
import com.rabbyte.e_flow_learning.modules.auth.dto.response.AuthResponse;
import com.rabbyte.e_flow_learning.modules.auth.dto.response.UserResponse;
import com.rabbyte.e_flow_learning.modules.user.domain.User;
import com.rabbyte.e_flow_learning.modules.auth.dto.request.RefreshTokenRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse refresh(RefreshTokenRequest request);
    void logout(RefreshTokenRequest request);
    UserResponse me(User user);
}
