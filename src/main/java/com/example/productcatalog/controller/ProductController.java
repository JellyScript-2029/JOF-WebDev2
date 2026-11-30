package com.example.productcatalog.controller;

import com.example.productcatalog.dto.ProductRequestDTO;
import com.example.productcatalog.dto.ProductResponseDTO;
import com.example.productcatalog.entity.ProductStatus;
import com.example.productcatalog.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Set;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    // only these fields may be used in ?sort=... (anything else -> 400 instead of a 500)
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("id", "name", "sku", "price", "stockQuantity", "status");

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponseDTO> createProduct(@Valid @RequestBody ProductRequestDTO request) {
        ProductResponseDTO created = productService.createProduct(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created); // 201
    }

    // GET /api/products?page=0&size=2&sort=name,asc&categoryId=1
    // page size is capped by spring.data.web.pageable.max-page-size (50) in application.properties
    @GetMapping
    public Page<ProductResponseDTO> getProducts(
            @RequestParam(required = false) Long categoryId,
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        validateSort(pageable);
        return productService.getProducts(categoryId, pageable);
    }

    // GET /api/products/status/ACTIVE  (uses the custom @Query repository method)
    @GetMapping("/status/{status}")
    public Page<ProductResponseDTO> getProductsByStatus(
            @PathVariable ProductStatus status,
            @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        validateSort(pageable);
        return productService.getProductsByStatus(status, pageable);
    }

    @GetMapping("/{id}")
    public ProductResponseDTO getProductById(@PathVariable Long id) {
        return productService.getProductById(id); // 200
    }

    @PutMapping("/{id}")
    public ProductResponseDTO updateProduct(@PathVariable Long id,
                                            @Valid @RequestBody ProductRequestDTO request) {
        return productService.updateProduct(id, request); // 200
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build(); // 204
    }

    private void validateSort(Pageable pageable) {
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new IllegalArgumentException("Cannot sort by '" + order.getProperty()
                        + "'. Allowed fields: " + SORTABLE_FIELDS);
            }
        }
    }
}
