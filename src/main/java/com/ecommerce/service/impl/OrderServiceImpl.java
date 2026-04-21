package com.ecommerce.service.impl;

import com.ecommerce.dto.request.OrderRequest;
import com.ecommerce.dto.response.OrderResponse;
import com.ecommerce.entity.*;
import com.ecommerce.exception.BusinessException;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.*;
import com.ecommerce.service.CartService;
import com.ecommerce.service.EmailService;
import com.ecommerce.service.OrderService;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final CartService cartService;
    private final EmailService emailService;
    private final CouponServiceImpl couponService;

    @Override
    @Transactional
    public OrderResponse placeOrder(Long tenantId, Long userId, OrderRequest request) {
        Cart cart = cartRepository.findByUserIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new BusinessException("Cart not found for user"));

        if (cart.getItems().isEmpty()) {
            throw new BusinessException("Cannot place order with an empty cart");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        // ── 1. Build order items and validate stock ───────────────────────
        List<OrderItem> orderItems = cart.getItems().stream().map(cartItem -> {
            Product product = cartItem.getProduct();
            if (product.getStockQuantity() < cartItem.getQuantity()) {
                throw new BusinessException("Insufficient stock for: " + product.getName()
                        + ". Available: " + product.getStockQuantity());
            }
            product.setStockQuantity(product.getStockQuantity() - cartItem.getQuantity());
            productRepository.save(product);

            return OrderItem.builder()
                    .product(product)
                    .quantity(cartItem.getQuantity())
                    .unitPrice(product.getPrice())
                    .build();
        }).collect(Collectors.toList());

        BigDecimal subtotal = orderItems.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // ── 2. Apply coupon discount ──────────────────────────────────────
        BigDecimal discountAmount = BigDecimal.ZERO;
        String couponCode = null;
        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            couponCode = request.getCouponCode().trim().toUpperCase();
            discountAmount = couponService.calculateDiscountAmount(tenantId, couponCode, subtotal);
            couponService.incrementUseCount(tenantId, couponCode);
        }

        // ── 3. Verify Stripe payment if paymentIntentId supplied ──────────
        Order.PaymentStatus paymentStatus = Order.PaymentStatus.UNPAID;
        String intentId = request.getStripePaymentIntentId();
        if (intentId != null && !intentId.isBlank()) {
            try {
                PaymentIntent pi = PaymentIntent.retrieve(intentId);
                if (!"succeeded".equals(pi.getStatus())) {
                    throw new BusinessException("Payment has not been completed. Status: " + pi.getStatus());
                }
                paymentStatus = Order.PaymentStatus.PAID;
            } catch (StripeException e) {
                log.error("Stripe verification failed for intent {}: {}", intentId, e.getMessage());
                throw new BusinessException("Payment verification failed. Please try again.");
            }
        }

        // ── 4. Build & save order ─────────────────────────────────────────
        Order order = Order.builder()
                .user(user)
                .items(orderItems)
                .status(Order.OrderStatus.PENDING)
                .totalAmount(subtotal)
                .discountAmount(discountAmount)
                .couponCode(couponCode)
                .stripePaymentIntentId(intentId)
                .paymentStatus(paymentStatus)
                .shippingAddress(request.getShippingAddress())
                .tenantId(tenantId)
                .build();

        orderItems.forEach(item -> item.setOrder(order));
        Order savedOrder = orderRepository.save(order);

        // ── 5. Persist Payment record ─────────────────────────────────────
        if (intentId != null && !intentId.isBlank()) {
            Payment payment = Payment.builder()
                    .order(savedOrder)
                    .stripePaymentIntentId(intentId)
                    .amount(subtotal.subtract(discountAmount))
                    .currency("inr")
                    .status(Payment.PaymentStatus.SUCCEEDED)
                    .build();
            paymentRepository.save(payment);
        }

        // ── 6. Clear cart ─────────────────────────────────────────────────
        cartService.clearCart(tenantId, userId);

        // ── 7. Send confirmation email (async) ────────────────────────────
        emailService.sendOrderConfirmationEmail(savedOrder);

        log.info("Order placed: id={} userId={} total={} discount={} paymentStatus={}",
                savedOrder.getId(), userId, subtotal, discountAmount, paymentStatus);
        return OrderResponse.from(savedOrder);
    }

    @Override
    public OrderResponse getOrderById(Long tenantId, Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndTenantId(orderId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!order.getUser().getId().equals(userId)) {
            throw new BusinessException("Order does not belong to this user");
        }
        return OrderResponse.from(order);
    }

    @Override
    public Page<OrderResponse> getUserOrders(Long tenantId, Long userId, Pageable pageable) {
        return orderRepository.findByUserIdAndTenantId(userId, tenantId, pageable).map(OrderResponse::from);
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long tenantId, Long orderId, Order.OrderStatus status) {
        Order order = orderRepository.findByIdAndTenantId(orderId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        validateStatusTransition(order.getStatus(), status);
        order.setStatus(status);
        Order saved = orderRepository.save(order);
        emailService.sendOrderStatusUpdateEmail(saved);
        log.info("Order {} status updated to {}", orderId, status);
        return OrderResponse.from(saved);
    }

    @Override
    @Transactional
    public void cancelOrder(Long tenantId, Long userId, Long orderId) {
        Order order = orderRepository.findByIdAndTenantId(orderId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!order.getUser().getId().equals(userId)) {
            throw new BusinessException("Order does not belong to this user");
        }
        if (order.getStatus() == Order.OrderStatus.SHIPPED ||
            order.getStatus() == Order.OrderStatus.DELIVERED) {
            throw new BusinessException("Cannot cancel an order that has already been shipped or delivered");
        }
        order.getItems().forEach(item -> {
            Product product = item.getProduct();
            product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
            productRepository.save(product);
        });
        order.setStatus(Order.OrderStatus.CANCELLED);
        Order saved = orderRepository.save(order);
        emailService.sendOrderStatusUpdateEmail(saved);
        log.info("Order {} cancelled by user {}", orderId, userId);
    }

    private void validateStatusTransition(Order.OrderStatus current, Order.OrderStatus next) {
        boolean valid = switch (current) {
            case PENDING   -> next == Order.OrderStatus.CONFIRMED || next == Order.OrderStatus.CANCELLED;
            case CONFIRMED -> next == Order.OrderStatus.SHIPPED   || next == Order.OrderStatus.CANCELLED;
            case SHIPPED   -> next == Order.OrderStatus.DELIVERED;
            default        -> false;
        };
        if (!valid) {
            throw new BusinessException("Invalid status transition: " + current + " → " + next);
        }
    }
}
