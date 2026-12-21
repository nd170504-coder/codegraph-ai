package io.github.nd170504.codegraph.service;

import io.github.nd170504.codegraph.dto.request.LoginRequest;
import io.github.nd170504.codegraph.dto.request.RegisterRequest;
import io.github.nd170504.codegraph.dto.response.AuthResponse;
import io.github.nd170504.codegraph.dto.response.UserResponse;

public interface AuthService {

    UserResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    UserResponse getCurrentUser(String userId);

}
