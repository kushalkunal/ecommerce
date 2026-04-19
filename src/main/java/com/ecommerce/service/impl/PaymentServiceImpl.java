package com.ecommerce.service.impl;

import com.ecommerce.dto.response.PaymentResponse;
import com.ecommerce.entity.Order;
import com.ecommerce.entity.Payment;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.PaymentRepository;
import com.ecommerce.service.EmailService;
import com.ecommerce.service.PaymentService;
import com.stripe.Stripe;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.StripeObject;
import com.stripe.net.Webhook;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final EmailService emailService;
    private final String webhookSecret;

    public PaymentServiceImpl(
            PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            EmailService emailService,
            @Value("${stripe.secret-key}") String secretKey,
            @Value("${stripe.webhook-secret:}") String webhookSecret) {
        Stripe.apiKey = secretKey;
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.emailService = emailService;
        this.webhookSecret = webhookSecret;
    }

    @Override
    public PaymentResponse createPaymentIntent(Long userId, BigDecimal amount, String currency) {
        try {
            // Stripe amounts are in smallest unit (paise for INR, cents for USD)
            long amountInSmallestUnit = amount.multiply(BigDecimal.valueOf(100)).longValue();

            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amountInSmallestUnit)
                    .setCurrency(currency.toLowerCase())
                    .addPaymentMethodType("card")
                    .putMetadata("userId", userId.toString())
                    .setDescription("ShopZone Order")
                    .build();

            PaymentIntent intent = PaymentIntent.create(params);

            log.info("PaymentIntent created: {} for userId={} amount={}", intent.getId(), userId, amount);

            return PaymentResponse.builder()
                    .paymentIntentId(intent.getId())
                    .clientSecret(intent.getClientSecret())
                    .amount(amount)
                    .currency(currency)
                    .status(intent.getStatus())
                    .build();
        } catch (StripeException e) {
            log.error("Stripe error creating payment intent: {}", e.getMessage());
            throw new BusinessException("Payment initialization failed: " + e.getMessage());
        }
    }

    @Override
    public PaymentResponse verifyPayment(String paymentIntentId) {
        try {
            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);
            return PaymentResponse.builder()
                    .paymentIntentId(intent.getId())
                    .clientSecret(intent.getClientSecret())
                    .amount(BigDecimal.valueOf(intent.getAmount()).divide(BigDecimal.valueOf(100)))
                    .currency(intent.getCurrency())
                    .status(intent.getStatus())
                    .build();
        } catch (StripeException e) {
            log.error("Stripe error verifying payment: {}", e.getMessage());
            throw new BusinessException("Payment verification failed: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public void handleWebhook(String payload, String sigHeader) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.warn("Stripe webhook secret not configured — skipping signature verification");
            return;
        }
        Event event;
        try {
            event = Webhook.constructEvent(payload, sigHeader, webhookSecret);
        } catch (SignatureVerificationException e) {
            log.error("Webhook signature verification failed: {}", e.getMessage());
            throw new BusinessException("Invalid webhook signature");
        }

        log.info("Stripe webhook received: type={}", event.getType());

        switch (event.getType()) {
            case "payment_intent.succeeded" -> {
                Optional<StripeObject> paymentIntentOpt = event.getDataObjectDeserializer().getObject();
                paymentIntentOpt.ifPresent(obj -> {
                    PaymentIntent pi = (PaymentIntent) obj;
                    updatePaymentStatus(pi.getId(), Payment.PaymentStatus.SUCCEEDED);
                    // Update order payment status
                    orderRepository.findByStripePaymentIntentId(pi.getId()).ifPresent(order -> {
                        order.setPaymentStatus(Order.PaymentStatus.PAID);
                        orderRepository.save(order);
                        emailService.sendOrderConfirmationEmail(order);
                    });
                });
            }
            case "payment_intent.payment_failed" -> {
                Optional<StripeObject> obj = event.getDataObjectDeserializer().getObject();
                obj.ifPresent(o -> updatePaymentStatus(((PaymentIntent) o).getId(), Payment.PaymentStatus.FAILED));
            }
            case "charge.refunded" -> {
                log.info("Charge refunded - update order status accordingly");
            }
            default -> log.debug("Unhandled webhook event: {}", event.getType());
        }
    }

    private void updatePaymentStatus(String intentId, Payment.PaymentStatus status) {
        paymentRepository.findByStripePaymentIntentId(intentId).ifPresent(p -> {
            p.setStatus(status);
            paymentRepository.save(p);
        });
    }
}
