package com.example.product.service;

import com.example.product.dto.ProductRequest;
import com.example.product.dto.ProductResponse;
import com.example.product.model.Product;
import com.example.product.repository.ProductRepository;
import com.example.product.search.ProductDocument;
import com.example.product.search.ProductSearchRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductSearchRepository productSearchRepository;

    // ─── CRUD ────────────────────────────────────────────────────────────────

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .category(request.getCategory())
                .price(request.getPrice())
                .stock(request.getStock())
                .syncedToEs(false)
                .build();

        product = productRepository.save(product);
        log.info("Created product id={} name={}", product.getId(), product.getName());
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getOrThrow(id);
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setCategory(request.getCategory());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setSyncedToEs(false); // mark for re-sync
        product = productRepository.save(product);
        log.info("Updated product id={}", product.getId());
        return toResponse(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = getOrThrow(id);
        productRepository.delete(product);
        // Also remove from Elasticsearch
        productSearchRepository.deleteById(String.valueOf(id));
        log.info("Deleted product id={}", id);
    }

    // ─── Elasticsearch search ────────────────────────────────────────────────

    public List<ProductDocument> search(String keyword) {
        log.debug("Searching Elasticsearch for keyword='{}'", keyword);
        return productSearchRepository
                .findByNameContainingOrDescriptionContaining(keyword, keyword);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Product getOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + id));
    }

    private ProductResponse toResponse(Product p) {
        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .category(p.getCategory())
                .price(p.getPrice())
                .stock(p.getStock())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
