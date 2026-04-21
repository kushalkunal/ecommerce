package com.ecommerce.service.impl;

import com.ecommerce.entity.EmailOtp;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.repository.EmailOtpRepository;
import com.ecommerce.service.EmailService;
import com.ecommerce.service.OtpService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpServiceImpl implements OtpService {

    private static final int OTP_EXPIRY_MINUTES = 5;

    private final EmailOtpRepository otpRepository;
    private final EmailService       emailService;

    @Override
    @Transactional
    public void generateAndSend(String email, Long tenantId) {
        // Invalidate any previous unused OTPs for this email+tenant
        otpRepository.invalidateAll(email, tenantId);

        String code = String.valueOf(100_000 + new SecureRandom().nextInt(900_000));

        otpRepository.save(EmailOtp.builder()
                .email(email)
                .tenantId(tenantId)
                .otpCode(code)
                .expiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES))
                .build());

        emailService.sendOtpEmail(email, code);   // async — non-blocking
        log.info("OTP issued for {} (tenant={})", email, tenantId);
    }

    @Override
    @Transactional
    public void verify(String email, Long tenantId, String otpCode) {
        EmailOtp otp = otpRepository
                .findTopByEmailAndTenantIdAndUsedFalseOrderByCreatedAtDesc(email, tenantId)
                .orElseThrow(() -> new BusinessException(
                        "No active OTP found for this email. Please request a new one."));

        if (LocalDateTime.now().isAfter(otp.getExpiresAt())) {
            throw new BusinessException("OTP has expired. Please request a new one.");
        }
        if (!otp.getOtpCode().equals(otpCode)) {
            throw new BusinessException("Invalid OTP. Please try again.");
        }

        otp.setUsed(true);
        otpRepository.save(otp);
    }
}
