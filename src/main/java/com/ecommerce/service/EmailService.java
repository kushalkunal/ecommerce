package com.ecommerce.service;

import com.ecommerce.entity.Order;

/**
 * Interface-based email service — allows switching providers
 * (Gmail SMTP → Brevo → SendGrid) without touching callers.
 */
public interface EmailService {
    void sendOtpEmail(String toEmail, String otp);
    void sendWelcomeEmail(String toEmail, String firstName);
    void sendOrderConfirmationEmail(Order order);
    void sendOrderStatusUpdateEmail(Order order);
    void sendPasswordResetEmail(String toEmail, String firstName, String resetToken);
}
