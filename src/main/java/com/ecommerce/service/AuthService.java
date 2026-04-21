package com.ecommerce.service;

import com.ecommerce.dto.request.LoginRequest;
import com.ecommerce.dto.request.RegisterRequest;
import com.ecommerce.dto.response.AuthResponse;

public interface AuthService {
    /** Step 1 – create unverified user, send OTP. Returns message for the caller. */
    String register(Long tenantId, RegisterRequest request);

    /** Step 2 – verify OTP, mark user verified, return JWT. */
    AuthResponse verifyRegistration(Long tenantId, String email, String otp);

    /** Resend a fresh OTP to an unverified user. */
    void resendOtp(Long tenantId, String email);

    AuthResponse login(Long tenantId, LoginRequest request);
    AuthResponse refreshToken(String refreshToken);
}
