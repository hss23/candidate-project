package com.example.inventorymngt.dto;

import com.example.inventorymngt.entity.Category;
import com.example.inventorymngt.entity.ProductEntitiy;

// The storefront view of a product. Deliberately carries an inStock flag instead of the stock
// count: exact inventory levels are internal to the IMS and must not be exposed to customers.
public record StoreProductResponse(
        Long id,
        String name,
        String description,
        Category category,
        Double price,
        boolean inStock) {

    public static StoreProductResponse from(ProductEntitiy product) {
        return new StoreProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getCategory(),
                product.getPrice(),
                product.getStock() != null && product.getStock() > 0);
    }
}
