package com.ecommerce.service;

public interface OtpService {
    /** Generate a 6-digit OTP, persist it, and email it to the user. */
    void generateAndSend(String email, Long tenantId);

    /** Verify the OTP. Throws {@link com.ecommerce.exception.BusinessException} if invalid/expired. */
    void verify(String email, Long tenantId, String otpCode);
}
