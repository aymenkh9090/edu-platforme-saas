package com.school.tenant.service;

import com.school.tenant.dto.request.LoginRequest;
import com.school.tenant.dto.request.RefreshTokenRequest;
import com.school.tenant.dto.response.JwtResponse;
import com.school.tenant.dto.response.RefreshTokenResponse;

public interface AuthService {

    JwtResponse login(LoginRequest request);

    boolean validateToken(String token);

    RefreshTokenResponse refreshToken(RefreshTokenRequest request);

    void revokeRefreshToken(String refreshToken);
}
