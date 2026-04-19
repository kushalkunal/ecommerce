package com.ecommerce.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Place an order from current cart")
public class OrderRequest {

    @NotBlank
    @Schema(description = "Delivery address", example = "123 Main Street, Mumbai, 400001")
    private String shippingAddress;

    @Schema(description = "Stripe PaymentIntent ID — required when paying by card")
    private String stripePaymentIntentId;

    @Schema(description = "Optional coupon code to apply discount", example = "WELCOME10")
    private String couponCode;
}
