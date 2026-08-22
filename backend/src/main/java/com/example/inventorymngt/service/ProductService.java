package com.example.inventorymngt.service;

import com.example.inventorymngt.entity.ProductEntitiy;
import com.example.inventorymngt.entity.ProductRepo;
import com.example.inventorymngt.exception.BusinessRuleException;
import com.example.inventorymngt.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepo productRepo;

    public ProductService(ProductRepo productRepo) {
        this.productRepo = productRepo;
    }

    public List<ProductEntitiy> getProducts() {
        return productRepo.findByDeletedAtIsNull();
    }

    public ProductEntitiy getProduct(Long id) {
        return productRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundException.product(id));
    }

    // New products always start at zero stock: a client cannot seed inventory through create.
    public ProductEntitiy addProduct(ProductEntitiy product) {
        product.setId(null);
        product.setStock(0);
        return productRepo.save(product);
    }

    // Only name, description, category and price are editable. Stock is deliberately left out so
    // that inventory can only move through adjustments and orders.
    @Transactional
    public ProductEntitiy updateProduct(Long id, ProductEntitiy product) {
        ProductEntitiy existing = productRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundException.product(id));
        existing.setName(product.getName());
        existing.setDescription(product.getDescription());
        existing.setCategory(product.getCategory());
        existing.setPrice(product.getPrice());
        return productRepo.save(existing);
    }

    // Soft delete: the row stays so that orders referencing this product keep their link, but the
    // product disappears from every listing, both the catalog and the storefront.
    @Transactional
    public void deleteProduct(Long id) {
        ProductEntitiy product = productRepo.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> NotFoundException.product(id));
        product.setDeletedAt(LocalDateTime.now());
        productRepo.save(product);
    }

    // Amount may be positive or negative. The row is locked for the same reason order placement
    // locks it: two adjustments landing together must not read the same starting figure.
    @Transactional
    public ProductEntitiy adjustStock(Long id, Integer amount) {
        if (amount == null || amount == 0) {
            throw new BusinessRuleException("Stock adjustment amount must be a non-zero whole number");
        }

        ProductEntitiy product = productRepo.findByIdAndDeletedAtIsNullForUpdate(id)
                .orElseThrow(() -> NotFoundException.product(id));

        int current = product.getStock() == null ? 0 : product.getStock();
        long updated = (long) current + amount;

        if (updated < 0) {
            throw new BusinessRuleException(
                    "Cannot reduce stock below zero: " + current + " in stock, "
                            + Math.abs((long) amount) + " requested");
        }
        if (updated > ProductEntitiy.MAX_STOCK) {
            throw new BusinessRuleException(
                    "Stock cannot exceed " + ProductEntitiy.MAX_STOCK);
        }

        product.setStock((int) updated);
        return productRepo.save(product);
    }
}
