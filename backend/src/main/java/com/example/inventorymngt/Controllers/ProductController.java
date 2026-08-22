package com.example.inventorymngt.Controllers;

import com.example.inventorymngt.entity.ProductEntitiy;
import com.example.inventorymngt.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<ProductEntitiy> list() {
        return productService.getProducts();
    }

    @GetMapping("/{id}")
    public ProductEntitiy get(@PathVariable Long id) {
        return productService.getProduct(id);
    }

    @PostMapping
    public ResponseEntity<ProductEntitiy> add(@Valid @RequestBody ProductEntitiy payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.addProduct(payload));
    }

    @PutMapping("/{id}")
    public ProductEntitiy update(@PathVariable Long id, @Valid @RequestBody ProductEntitiy payload) {
        return productService.updateProduct(id, payload);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/stock")
    public ProductEntitiy adjustStock(@PathVariable Long id, @RequestParam Integer amount) {
        return productService.adjustStock(id, amount);
    }
}
