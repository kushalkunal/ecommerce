package com.ecommerce.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Add item to cart")
public class CartItemRequest {

    @NotNull
    @Schema(description = "Product ID to add", example = "1")
    private Long productId;

    @NotNull @Min(1)
    @Schema(description = "Quantity to add", example = "2")
    private Integer quantity;
}
