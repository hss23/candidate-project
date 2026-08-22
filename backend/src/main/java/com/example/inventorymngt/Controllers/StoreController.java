package com.example.inventorymngt.Controllers;

import com.example.inventorymngt.dto.StoreProductResponse;
import com.example.inventorymngt.service.ProductService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// The customer facing view of the catalog the IMS manages. It reads through ProductService so
// both systems share one source of truth, but maps to a response that hides stock counts.
@RestController
@RequestMapping("/api/store/products")
public class StoreController {

    private final ProductService productService;

    public StoreController(ProductService productService) {
        this.productService = productService;
    }

    // Out of stock products stay listed; the client marks them unavailable.
    @GetMapping
    public List<StoreProductResponse> list() {
        return productService.getProducts().stream()
                .map(StoreProductResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public StoreProductResponse get(@PathVariable Long id) {
        return StoreProductResponse.from(productService.getProduct(id));
    }
}
