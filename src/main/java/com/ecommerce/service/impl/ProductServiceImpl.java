package com.ecommerce.service.impl;

import com.ecommerce.dto.request.ProductRequest;
import com.ecommerce.dto.response.ProductResponse;
import com.ecommerce.entity.Product;
import com.ecommerce.exception.ResourceNotFoundException;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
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
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    @Transactional
    public ProductResponse createProduct(Long tenantId, ProductRequest request) {
        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .category(request.getCategory())
                .imageUrl(request.getImageUrl())
                .discountPercent(request.getDiscountPercent())
                .active(true)
                .tenantId(tenantId)
                .build();
        return ProductResponse.from(productRepository.save(product));
    }

    @Override
    public ProductResponse getProductById(Long tenantId, Long id) {
        log.debug("Fetching product {} for tenant {} from DB (cache miss)", id, tenantId);
        return productRepository.findById(id)
                .filter(p -> p.isActive() && p.getTenantId().equals(tenantId))
                .map(ProductResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    @Override
    public Page<ProductResponse> getAllProducts(Long tenantId, Pageable pageable) {
        return productRepository.findByActiveTrueAndTenantId(tenantId, pageable).map(ProductResponse::from);
    }

    @Override
    public Page<ProductResponse> getProductsByCategory(Long tenantId, String category, Pageable pageable) {
        return productRepository.findByCategoryAndActiveTrueAndTenantId(category, tenantId, pageable)
                .map(ProductResponse::from);
    }

    @Override
    public Page<ProductResponse> searchProducts(Long tenantId, String keyword, Pageable pageable) {
        return productRepository.searchByKeywordAndTenantId(keyword, tenantId, pageable).map(ProductResponse::from);
    }

    @Override
    public List<ProductResponse> getProductsByPriceRange(Long tenantId, BigDecimal min, BigDecimal max) {
        return productRepository.findByPriceRangeAndTenantId(min, max, tenantId).stream()
                .map(ProductResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long tenantId, Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .filter(p -> p.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStockQuantity(request.getStockQuantity());
        product.setCategory(request.getCategory());
        product.setImageUrl(request.getImageUrl());
        product.setDiscountPercent(request.getDiscountPercent());

        return ProductResponse.from(productRepository.save(product));
    }

    @Override
    @Transactional
    public void deleteProduct(Long tenantId, Long id) {
        Product product = productRepository.findById(id)
                .filter(p -> p.getTenantId().equals(tenantId))
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
        product.setActive(false);
        productRepository.save(product);
    }

    @Override
    public List<String> getAllCategories(Long tenantId) {
        return productRepository.findDistinctCategoryByActiveTrueAndTenantId(tenantId);
    }
}
