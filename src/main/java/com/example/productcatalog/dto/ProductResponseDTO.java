package com.example.productcatalog.dto;

import com.example.productcatalog.entity.ProductStatus;

import java.math.BigDecimal;

public record ProductResponseDTO(
        Long id,
        String name,
        String sku,
        BigDecimal price,
        Integer stockQuantity,
        ProductStatus status,
        Long categoryId,
        String categoryName) {
}
