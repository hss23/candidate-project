package com.example.inventorymngt.Controllers;

import com.example.inventorymngt.entity.Category;
import com.example.inventorymngt.entity.ProductEntitiy;
import com.example.inventorymngt.exception.NotFoundException;
import com.example.inventorymngt.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StoreController.class)
class StoreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    private static ProductEntitiy product(Long id, String name, int stock) {
        ProductEntitiy product = new ProductEntitiy();
        product.setId(id);
        product.setName(name);
        product.setDescription("Lightweight trainers.");
        product.setCategory(Category.HOME_AND_GARDEN);
        product.setPrice(89.50);
        product.setStock(stock);
        return product;
    }

    @Test
    @DisplayName("the storefront never exposes exact stock counts, only availability")
    void hidesStockCounts() throws Exception {
        when(productService.getProducts()).thenReturn(List.of(product(1L, "Running Shoes", 12)));

        mockMvc.perform(get("/api/store/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].inStock").value(true))
                // The whole point of the store DTO: no stock field may reach a customer.
                .andExpect(jsonPath("$[0].stock").doesNotExist())
                .andExpect(jsonPath("$[0].deletedAt").doesNotExist());
    }

    @Test
    @DisplayName("out of stock products stay listed but are flagged unavailable")
    void listsOutOfStockProducts() throws Exception {
        when(productService.getProducts()).thenReturn(List.of(product(3L, "Ceramic Planter", 0)));

        mockMvc.perform(get("/api/store/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].inStock").value(false));
    }

    @Test
    @DisplayName("categories are serialised using the labels from the spec")
    void serialisesCategoryLabel() throws Exception {
        when(productService.getProducts()).thenReturn(List.of(product(1L, "Ceramic Planter", 1)));

        mockMvc.perform(get("/api/store/products"))
                .andExpect(jsonPath("$[0].category").value("Home & Garden"));
    }

    @Test
    @DisplayName("a deleted or unknown product returns 404")
    void unknownProductIsNotFound() throws Exception {
        when(productService.getProduct(anyLong())).thenThrow(NotFoundException.product(99L));

        mockMvc.perform(get("/api/store/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Product 99 was not found"));
    }
}
