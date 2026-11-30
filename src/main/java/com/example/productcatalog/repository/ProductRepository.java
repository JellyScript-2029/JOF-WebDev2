package com.example.productcatalog.repository;

import com.example.productcatalog.entity.Product;
import com.example.productcatalog.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // derived queries
    Optional<Product> findBySku(String sku);

    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    boolean existsByCategoryId(Long categoryId);

    // custom @Query with @Param
    @Query("SELECT p FROM Product p WHERE p.status = :status")
    Page<Product> findProductsByStatus(@Param("status") ProductStatus status, Pageable pageable);
}
