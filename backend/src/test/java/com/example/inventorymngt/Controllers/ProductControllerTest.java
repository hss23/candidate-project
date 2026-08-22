package com.example.inventorymngt.Controllers;

import com.example.inventorymngt.entity.Category;
import com.example.inventorymngt.entity.ProductEntitiy;
import com.example.inventorymngt.exception.BusinessRuleException;
import com.example.inventorymngt.exception.NotFoundException;
import com.example.inventorymngt.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    private static ProductEntitiy product() {
        ProductEntitiy product = new ProductEntitiy();
        product.setId(1L);
        product.setName("Running Shoes");
        product.setCategory(Category.SPORTS);
        product.setPrice(89.50);
        product.setStock(0);
        return product;
    }

    @Test
    @DisplayName("creating a product returns 201")
    void createsProduct() throws Exception {
        when(productService.addProduct(any())).thenReturn(product());

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Running Shoes\",\"category\":\"Sports\",\"price\":89.50}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stock").value(0))
                .andExpect(jsonPath("$.category").value("Sports"));
    }

    @Test
    @DisplayName("a blank name is rejected with a field error")
    void rejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \",\"category\":\"Sports\",\"price\":10.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("name is required"));

        verify(productService, never()).addProduct(any());
    }

    @Test
    @DisplayName("a missing category is rejected")
    void rejectsMissingCategory() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Running Shoes\",\"price\":10.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.category").value("category is required"));
    }

    @Test
    @DisplayName("a category outside the spec list is rejected, naming the valid values")
    void rejectsUnknownCategory() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Running Shoes\",\"category\":\"Nope\",\"price\":10.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("Unknown category")))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("Home & Garden")));
    }

    @Test
    @DisplayName("a negative price is rejected")
    void rejectsNegativePrice() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Running Shoes\",\"category\":\"Sports\",\"price\":-1.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
    }

    @Test
    @DisplayName("a price beyond the allowed maximum is rejected")
    void rejectsPriceAboveMaximum() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Running Shoes\",\"category\":\"Sports\",\"price\":100000.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").exists());
    }

    @Test
    @DisplayName("an unknown product returns 404 rather than a server error")
    void unknownProductIsNotFound() throws Exception {
        when(productService.getProduct(anyLong())).thenThrow(NotFoundException.product(99L));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("deleting a product returns 204")
    void deleteReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());

        verify(productService).deleteProduct(1L);
    }

    @Test
    @DisplayName("deleting an unknown product returns 404")
    void deleteUnknownIsNotFound() throws Exception {
        doThrow(NotFoundException.product(99L)).when(productService).deleteProduct(99L);

        mockMvc.perform(delete("/api/products/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("an adjustment that would take stock below zero is a 409")
    void negativeStockAdjustmentIsConflict() throws Exception {
        when(productService.adjustStock(anyLong(), anyInt()))
                .thenThrow(new BusinessRuleException(
                        "Cannot reduce stock below zero: 0 in stock, 1 requested"));

        mockMvc.perform(patch("/api/products/1/stock").param("amount", "-1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Cannot reduce stock below zero: 0 in stock, 1 requested"));
    }

    @Test
    @DisplayName("a valid stock adjustment returns the updated product")
    void adjustStockReturnsProduct() throws Exception {
        ProductEntitiy adjusted = product();
        adjusted.setStock(5);
        when(productService.adjustStock(1L, 5)).thenReturn(adjusted);

        mockMvc.perform(patch("/api/products/1/stock").param("amount", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(5));
    }
}
