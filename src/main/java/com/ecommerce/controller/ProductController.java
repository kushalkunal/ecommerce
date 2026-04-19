package com.ecommerce.controller;

import com.ecommerce.dto.request.ProductRequest;
import com.ecommerce.dto.response.ApiResponse;
import com.ecommerce.dto.response.ProductResponse;
import com.ecommerce.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/{tenantId}/products")
@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:3000}", allowCredentials = "true")

@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog — public read, admin write")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @Operation(summary = "Get all products", description = "Paginated product list. Use ?page=0&size=10&sort=price,asc")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getAllProducts(
            @PathVariable Long tenantId,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(productService.getAllProducts(tenantId, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID")
    public ResponseEntity<ApiResponse<ProductResponse>> getProduct(
            @PathVariable Long tenantId,
            @Parameter(description = "Product ID") @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(productService.getProductById(tenantId, id)));
    }

    @GetMapping("/category/{category}")
    @Operation(summary = "Get products by category")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> getByCategory(
            @PathVariable Long tenantId,
            @Parameter(description = "Category name e.g. Electronics") @PathVariable String category,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(productService.getProductsByCategory(tenantId, category, pageable)));
    }

    @GetMapping("/search")
    @Operation(summary = "Search products by keyword", description = "Searches in product name and description")
    public ResponseEntity<ApiResponse<Page<ProductResponse>>> search(
            @PathVariable Long tenantId,
            @Parameter(description = "Search keyword") @RequestParam String keyword,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(productService.searchProducts(tenantId, keyword, pageable)));
    }

    @GetMapping("/price-range")
    @Operation(summary = "Filter products by price range")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getByPriceRange(
            @PathVariable Long tenantId,
            @Parameter(description = "Minimum price") @RequestParam BigDecimal min,
            @Parameter(description = "Maximum price") @RequestParam BigDecimal max) {
        return ResponseEntity.ok(ApiResponse.success(productService.getProductsByPriceRange(tenantId, min, max)));
    }

    @GetMapping("/categories")
    @Operation(summary = "Get all distinct categories")
    public ResponseEntity<ApiResponse<List<String>>> getCategories(@PathVariable Long tenantId) {
        return ResponseEntity.ok(ApiResponse.success(productService.getAllCategories(tenantId)));
    }

    @PostMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @Operation(summary = "Create product", description = "TENANT_ADMIN only", security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @PathVariable Long tenantId,
            @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created", productService.createProduct(tenantId, request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @Operation(summary = "Update product", description = "TENANT_ADMIN only", security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long tenantId,
            @PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Product updated", productService.updateProduct(tenantId, id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @Operation(summary = "Delete product (soft delete)", description = "TENANT_ADMIN only — sets active=false", security = @SecurityRequirement(name = "Bearer Authentication"))
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @PathVariable Long tenantId,
            @PathVariable Long id) {
        productService.deleteProduct(tenantId, id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted", null));
    }
}
