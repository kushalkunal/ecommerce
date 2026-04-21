package com.ecommerce.controller;

import com.ecommerce.dto.request.LoginRequest;
import com.ecommerce.dto.request.RegisterRequest;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.AuthResponse;
import com.ecommerce.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:3000}", allowCredentials = "true")
@RequestMapping("/api/{tenantId}/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Register (with OTP), login and refresh JWT tokens")
public class AuthController {

    private final AuthService authService;

    // ── Step 1: Register — creates unverified user and sends OTP ──────────

    @PostMapping("/register")
    @Operation(summary = "Register (step 1)",
               description = "Creates an unverified account and sends a 6-digit OTP to the email. "
                             + "Call /verify-registration next to activate.")
    public ResponseEntity<ApiResponse<Map<String, String>>> register(
            @PathVariable Long tenantId,
            @Valid @RequestBody RegisterRequest request) {
        String message = authService.register(tenantId, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success(message,
                        Map.of("email", request.getEmail(), "nextStep", "POST /verify-registration")));
    }

    // ── Step 2: Verify OTP — activates account and returns JWT ────────────

    @PostMapping("/verify-registration")
    @Operation(summary = "Verify OTP (step 2)",
               description = "Verifies the OTP sent during registration. On success the account is "
                             + "activated and a JWT is returned.")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyRegistration(
            @PathVariable Long tenantId,
            @Valid @RequestBody VerifyOtpRequest request) {
        AuthResponse auth = authService.verifyRegistration(tenantId, request.getEmail(), request.getOtp());
        return ResponseEntity.ok(ApiResponse.success("Email verified. Welcome!", auth));
    }

    // ── Resend OTP ────────────────────────────────────────────────────────

    @PostMapping("/resend-otp")
    @Operation(summary = "Resend OTP",
               description = "Issues a fresh OTP and emails it. Only works for unverified accounts.")
    public ResponseEntity<ApiResponse<Void>> resendOtp(
            @PathVariable Long tenantId,
            @Valid @RequestBody ResendOtpRequest request) {
        authService.resendOtp(tenantId, request.getEmail());
        return ResponseEntity.ok(ApiResponse.success("New OTP sent to " + request.getEmail(), null));
    }

    // ── Login ─────────────────────────────────────────────────────────────

    @PostMapping("/login")
    @Operation(summary = "Login",
               description = "Authenticate with email + password. Email must be verified first.")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @PathVariable Long tenantId,
            @Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Login successful", authService.login(tenantId, request)));
    }

    // ── Refresh ───────────────────────────────────────────────────────────

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token",
               description = "Pass the refresh token in the 'Refresh-Token' header.")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @PathVariable Long tenantId,
            @RequestHeader("Refresh-Token") String refreshToken) {
        return ResponseEntity.ok(ApiResponse.success("Token refreshed", authService.refreshToken(refreshToken)));
    }

    // ── Request DTOs ──────────────────────────────────────────────────────

    @Data
    public static class VerifyOtpRequest {
        @NotBlank @Email
        private String email;

        @NotBlank @Size(min = 6, max = 6, message = "OTP must be exactly 6 digits")
        private String otp;
    }

    @Data
    public static class ResendOtpRequest {
        @NotBlank @Email
        private String email;
    }
}
