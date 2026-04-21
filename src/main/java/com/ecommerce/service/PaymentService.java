package com.ecommerce.service;

import com.ecommerce.dto.response.PaymentResponse;

import java.math.BigDecimal;

public interface PaymentService {
    PaymentResponse createPaymentIntent(Long userId, BigDecimal amount, String currency);
    PaymentResponse verifyPayment(String paymentIntentId);
    void handleWebhook(String payload, String sigHeader);
}
