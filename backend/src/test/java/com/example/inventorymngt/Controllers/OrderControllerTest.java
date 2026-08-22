package com.example.inventorymngt.Controllers;

import com.example.inventorymngt.dto.OrderResponse;
import com.example.inventorymngt.entity.OrderStatus;
import com.example.inventorymngt.exception.BusinessRuleException;
import com.example.inventorymngt.exception.NotFoundException;
import com.example.inventorymngt.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderService orderService;

    private static OrderResponse response(OrderStatus status) {
        return new OrderResponse(
                7L, status, 1L, 1L, "Running Shoes", 3,
                new BigDecimal("89.50"), new BigDecimal("268.50"), LocalDateTime.now());
    }

    @Test
    @DisplayName("a placed order returns 201 with the created order")
    void placesOrder() throws Exception {
        when(orderService.placeOrder(any())).thenReturn(response(OrderStatus.CREATED));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"productId\":1,\"quantity\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.productName").value("Running Shoes"))
                .andExpect(jsonPath("$.totalAmount").value(268.50));
    }

    @Test
    @DisplayName("insufficient stock is a 409 carrying the reason")
    void insufficientStockIsConflict() throws Exception {
        when(orderService.placeOrder(any()))
                .thenThrow(new BusinessRuleException(
                        "Insufficient stock for Running Shoes: 2 available, 5 requested"));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"productId\":1,\"quantity\":5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "Insufficient stock for Running Shoes: 2 available, 5 requested"));
    }

    @Test
    @DisplayName("a quantity below one is rejected before it reaches the service")
    void rejectsQuantityBelowOne() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"productId\":1,\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.quantity").value("quantity must be at least 1"));
    }

    @Test
    @DisplayName("a quantity above 999 is rejected")
    void rejectsQuantityAboveMaximum() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"productId\":1,\"quantity\":1000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.quantity").exists());
    }

    @Test
    @DisplayName("a missing product id is rejected")
    void rejectsMissingProductId() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"quantity\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.productId").value("productId is required"));
    }

    @Test
    @DisplayName("order history is filtered by the requested user")
    void filtersHistoryByUser() throws Exception {
        when(orderService.listOrders(1L)).thenReturn(List.of(response(OrderStatus.CREATED)));

        mockMvc.perform(get("/api/orders").param("userId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.hasSize(1)));

        verify(orderService).listOrders(eq(1L));
    }

    @Test
    @DisplayName("listing without a user id asks for every order")
    void listsAllOrders() throws Exception {
        when(orderService.listOrders(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/orders")).andExpect(status().isOk());

        verify(orderService).listOrders(null);
    }

    @Test
    @DisplayName("an unknown order returns 404")
    void unknownOrderIsNotFound() throws Exception {
        when(orderService.getOrder(anyLong())).thenThrow(NotFoundException.order(99L));

        mockMvc.perform(get("/api/orders/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Order 99 was not found"));
    }

    @Test
    @DisplayName("cancelling returns the updated order")
    void cancelsOrder() throws Exception {
        when(orderService.cancelOrder(7L)).thenReturn(response(OrderStatus.CANCELLED));

        mockMvc.perform(post("/api/orders/7/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("cancelling an already cancelled order is a 409")
    void doubleCancelIsConflict() throws Exception {
        when(orderService.cancelOrder(7L))
                .thenThrow(new BusinessRuleException("Order 7 is already CANCELLED and cannot be cancelled"));

        mockMvc.perform(post("/api/orders/7/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Order 7 is already CANCELLED and cannot be cancelled"));
    }
}
