package com.ecommerce.service;

import com.ecommerce.dto.request.ProductRequest;
import com.ecommerce.dto.response.ProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {
    ProductResponse createProduct(Long tenantId, ProductRequest request);
    ProductResponse getProductById(Long tenantId, Long id);
    Page<ProductResponse> getAllProducts(Long tenantId, Pageable pageable);
    Page<ProductResponse> getProductsByCategory(Long tenantId, String category, Pageable pageable);
    Page<ProductResponse> searchProducts(Long tenantId, String keyword, Pageable pageable);
    List<ProductResponse> getProductsByPriceRange(Long tenantId, BigDecimal min, BigDecimal max);
    ProductResponse updateProduct(Long tenantId, Long id, ProductRequest request);
    void deleteProduct(Long tenantId, Long id);
    List<String> getAllCategories(Long tenantId);
}
