package com.ecommerce.service.impl;

import com.ecommerce.dto.request.LoginRequest;
import com.ecommerce.dto.request.RegisterRequest;
import com.ecommerce.dto.response.AuthResponse;
import com.ecommerce.dto.response.UserResponse;
import com.ecommerce.entity.Cart;
import com.ecommerce.entity.User;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.UserRepository;
import com.ecommerce.service.AuthService;
import com.ecommerce.service.EmailService;
import com.ecommerce.service.OtpService;
import com.ecommerce.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository      userRepository;
    private final CartRepository      cartRepository;
    private final PasswordEncoder     passwordEncoder;
    private final JwtUtil             jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final EmailService        emailService;
    private final OtpService          otpService;

    // â”€â”€ Registration (2-step: register â†’ verify OTP) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Override
    @Transactional
    public String register(Long tenantId, RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.findByEmailAndTenantId(email, tenantId).isPresent()) {
            throw new BusinessException("Email already registered: " + email);
        }

        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(User.Role.USER)
                .tenantId(tenantId)
                .emailVerified(false)   // unverified until OTP confirmed
                .build();

        user = userRepository.save(user);
        cartRepository.save(Cart.builder().user(user).tenantId(tenantId).build());

        otpService.generateAndSend(email, tenantId);

        log.info("User registered (unverified): {} (tenant={})", email, tenantId);
        return "OTP sent to " + email + ". Please verify to activate your account.";
    }

    @Override
    @Transactional
    public AuthResponse verifyRegistration(Long tenantId, String email, String otp) {
        email = email.trim().toLowerCase();

        User user = userRepository.findByEmailAndTenantId(email, tenantId)
                .orElseThrow(() -> new BusinessException("User not found. Please register first."));

        if (user.isEmailVerified()) {
            throw new BusinessException("Email is already verified. Please log in.");
        }

        otpService.verify(email, tenantId, otp);   // throws on invalid/expired

        user.setEmailVerified(true);
        userRepository.save(user);

        // Send welcome email now that the user is fully verified
        emailService.sendWelcomeEmail(user.getEmail(), user.getFirstName());

        String accessToken  = jwtUtil.generateToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        log.info("Email verified â€” user activated: {} (tenant={})", email, tenantId);
        return buildAuthResponse(accessToken, refreshToken, user);
    }

    @Override
    @Transactional
    public void resendOtp(Long tenantId, String email) {
        email = email.trim().toLowerCase();

        User user = userRepository.findByEmailAndTenantId(email, tenantId)
                .orElseThrow(() -> new BusinessException("No account found for this email."));

        if (user.isEmailVerified()) {
            throw new BusinessException("Email is already verified. No OTP needed.");
        }

        otpService.generateAndSend(email, tenantId);
        log.info("OTP resent for {} (tenant={})", email, tenantId);
    }

    // â”€â”€ Login â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Override
    public AuthResponse login(Long tenantId, LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        User user = userRepository.findByEmailAndTenantId(request.getEmail(), tenantId)
                .orElseThrow(() -> new BusinessException("User not found in this tenant"));

        if (!user.isEmailVerified()) {
            throw new BusinessException(
                    "Email not verified. Please check your inbox for the OTP or request a new one.");
        }

        String accessToken  = jwtUtil.generateToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        log.info("User logged in: {} (tenant={})", user.getEmail(), tenantId);
        return buildAuthResponse(accessToken, refreshToken, user);
    }

    // â”€â”€ Refresh â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    @Override
    public AuthResponse refreshToken(String refreshToken) {
        String email = jwtUtil.extractUsername(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException("Invalid refresh token"));

        if (!jwtUtil.isTokenValid(refreshToken, user)) {
            throw new BusinessException("Refresh token expired or invalid");
        }

        String newAccessToken = jwtUtil.generateToken(user);
        return buildAuthResponse(newAccessToken, refreshToken, user);
    }

    // â”€â”€ Helpers â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private AuthResponse buildAuthResponse(String accessToken, String refreshToken, User user) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpirationTime())
                .user(UserResponse.from(user))
                .build();
    }
}
