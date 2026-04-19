package com.ecommerce.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Schema(description = "Create or update product request")
public class ProductRequest {

    @NotBlank
    @Schema(description = "Product name", example = "iPhone 15 Pro")
    private String name;

    @Schema(description = "Product description", example = "Apple flagship smartphone 2024")
    private String description;

    @NotNull @DecimalMin("0.01")
    @Schema(description = "Price in USD", example = "999.99")
    private BigDecimal price;

    @NotNull @Min(0)
    @Schema(description = "Available stock quantity", example = "50")
    private Integer stockQuantity;

    @NotBlank
    @Schema(description = "Category name", example = "Electronics")
    private String category;

    @Schema(description = "Product image URL", example = "https://example.com/image.jpg")
    private String imageUrl;

    @DecimalMin("0") @DecimalMax("100")
    @Schema(description = "Discount percentage (0-100)", example = "10.00")
    private java.math.BigDecimal discountPercent;
}
