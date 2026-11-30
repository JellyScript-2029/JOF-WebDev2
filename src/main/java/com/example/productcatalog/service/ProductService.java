package com.example.productcatalog.service;

import com.example.productcatalog.dto.ProductRequestDTO;
import com.example.productcatalog.dto.ProductResponseDTO;
import com.example.productcatalog.entity.Category;
import com.example.productcatalog.entity.Product;
import com.example.productcatalog.entity.ProductStatus;
import com.example.productcatalog.exception.ResourceNotFoundException;
import com.example.productcatalog.repository.CategoryRepository;
import com.example.productcatalog.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public ProductResponseDTO createProduct(ProductRequestDTO request) {
        Category category = findCategoryOrThrow(request.categoryId());

        Product product = new Product();
        applyRequest(product, request, category);
        return toResponse(productRepository.saveAndFlush(product));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponseDTO> getProducts(Long categoryId, Pageable pageable) {
        if (categoryId != null) {
            if (!categoryRepository.existsById(categoryId)) {
                throw new ResourceNotFoundException("Category not found with id: " + categoryId);
            }
            return productRepository.findByCategoryId(categoryId, pageable).map(this::toResponse);
        }
        return productRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponseDTO> getProductsByStatus(ProductStatus status, Pageable pageable) {
        return productRepository.findProductsByStatus(status, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponseDTO getProductById(Long id) {
        return toResponse(findProductOrThrow(id));
    }

    @Transactional
    public ProductResponseDTO updateProduct(Long id, ProductRequestDTO request) {
        Product product = findProductOrThrow(id);
        Category category = findCategoryOrThrow(request.categoryId());
        applyRequest(product, request, category);
        return toResponse(productRepository.saveAndFlush(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        productRepository.delete(findProductOrThrow(id));
    }

    // status is optional in the request: a new Product already defaults to ACTIVE, an existing one keeps its status
    private void applyRequest(Product product, ProductRequestDTO request, Category category) {
        product.setName(request.name());
        product.setSku(request.sku());
        product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity());
        if (request.status() != null) {
            product.setStatus(request.status());
        }
        product.setCategory(category);
    }

    private Product findProductOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private Category findCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));
    }

    // Runs inside the service transaction, so the lazy category can be read safely
    private ProductResponseDTO toResponse(Product product) {
        return new ProductResponseDTO(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getPrice(),
                product.getStockQuantity(),
                product.getStatus(),
                product.getCategory().getId(),
                product.getCategory().getName());
    }
}
