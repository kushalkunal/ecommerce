package com.ecommerce.controller;

import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.PaymentResponse;
import com.ecommerce.entity.User;
import com.ecommerce.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/{tenantId}/payments")
@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:3000}", allowCredentials = "true")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Stripe payment integration")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create-intent")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Create Stripe PaymentIntent",
               description = "Returns a clientSecret to use with Stripe.js on the frontend")
    public ResponseEntity<ApiResponse<PaymentResponse>> createIntent(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @RequestParam BigDecimal amount,
            @RequestParam(defaultValue = "inr") String currency) {
        return ResponseEntity.ok(ApiResponse.success(
                "Payment intent created",
                paymentService.createPaymentIntent(user.getId(), amount, currency)));
    }

    @GetMapping("/verify/{paymentIntentId}")
    @SecurityRequirement(name = "Bearer Authentication")
    @Operation(summary = "Verify payment status",
               description = "Verify a Stripe PaymentIntent status before placing order")
    public ResponseEntity<ApiResponse<PaymentResponse>> verify(
            @PathVariable Long tenantId,
            @AuthenticationPrincipal User user,
            @PathVariable String paymentIntentId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.verifyPayment(paymentIntentId)));
    }

    /**
     * Stripe webhook endpoint — must be public (no JWT auth).
     * Configure this URL in your Stripe dashboard: POST /ecom/v1/api/payments/webhook
     */
    @PostMapping("/webhook")
    @Operation(summary = "Stripe webhook receiver", description = "Internal — do not call directly")
    public ResponseEntity<String> webhook(
            @PathVariable Long tenantId,
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String sigHeader) {
        paymentService.handleWebhook(payload, sigHeader);
        return ResponseEntity.ok("received");
    }
}
