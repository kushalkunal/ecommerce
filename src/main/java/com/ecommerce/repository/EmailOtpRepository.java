package com.ecommerce.repository;

import com.ecommerce.entity.EmailOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {

    /** Latest unused OTP for this email+tenant (for verification). */
    Optional<EmailOtp> findTopByEmailAndTenantIdAndUsedFalseOrderByCreatedAtDesc(
            String email, Long tenantId);

    /** Mark all unused OTPs for this email+tenant as used (before issuing a new one). */
    @Modifying
    @Query("UPDATE EmailOtp e SET e.used = true " +
           "WHERE e.email = :email AND e.tenantId = :tenantId AND e.used = false")
    void invalidateAll(@Param("email") String email, @Param("tenantId") Long tenantId);
}
