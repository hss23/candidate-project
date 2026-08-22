package com.example.inventorymngt.service;

import com.example.inventorymngt.dto.OrderResponse;
import com.example.inventorymngt.dto.PlaceOrderRequest;
import com.example.inventorymngt.entity.Category;
import com.example.inventorymngt.entity.OrderEntity;
import com.example.inventorymngt.entity.OrderRepo;
import com.example.inventorymngt.entity.OrderStatus;
import com.example.inventorymngt.entity.ProductEntitiy;
import com.example.inventorymngt.entity.ProductRepo;
import com.example.inventorymngt.exception.BusinessRuleException;
import com.example.inventorymngt.exception.NotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Covers the OMS business rules from PRODUCT.md section 3.3. */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepo orderRepo;

    @Mock
    private ProductRepo productRepo;

    @InjectMocks
    private OrderService orderService;

    private static ProductEntitiy product(int stock) {
        ProductEntitiy product = new ProductEntitiy();
        product.setId(1L);
        product.setName("Running Shoes");
        product.setCategory(Category.SPORTS);
        product.setPrice(89.50);
        product.setStock(stock);
        return product;
    }

    private static OrderEntity order(OrderStatus status, int quantity, ProductEntitiy product) {
        OrderEntity order = new OrderEntity();
        order.setId(7L);
        order.setStatus(status);
        order.setUserId(1L);
        order.setProduct(product);
        order.setProductName(product.getName());
        order.setQuantity(quantity);
        order.setUnitPrice(new BigDecimal("89.50"));
        order.setTotalAmount(new BigDecimal("89.50").multiply(BigDecimal.valueOf(quantity)));
        return order;
    }

    private void echoOrderSave() {
        when(orderRepo.save(any(OrderEntity.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Nested
    @DisplayName("placing an order")
    class PlaceOrder {

        @Test
        @DisplayName("deducts the ordered quantity from stock")
        void deductsStock() {
            ProductEntitiy stocked = product(10);
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L)).thenReturn(Optional.of(stocked));
            echoOrderSave();

            orderService.placeOrder(new PlaceOrderRequest(1L, 1L, 3));

            assertThat(stocked.getStock()).isEqualTo(7);
        }

        @Test
        @DisplayName("captures the product name and unit price at the time of the order")
        void snapshotsProductDetails() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L)).thenReturn(Optional.of(product(10)));
            echoOrderSave();

            OrderResponse response = orderService.placeOrder(new PlaceOrderRequest(1L, 1L, 3));

            assertThat(response.productName()).isEqualTo("Running Shoes");
            assertThat(response.unitPrice()).isEqualByComparingTo("89.50");
            assertThat(response.status()).isEqualTo(OrderStatus.CREATED);
        }

        @Test
        @DisplayName("computes the total as quantity times unit price, to two decimal places")
        void computesTotal() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L)).thenReturn(Optional.of(product(10)));
            echoOrderSave();

            OrderResponse response = orderService.placeOrder(new PlaceOrderRequest(1L, 1L, 3));

            assertThat(response.totalAmount()).isEqualByComparingTo("268.50");
            assertThat(response.totalAmount().scale()).isEqualTo(2);
        }

        @Test
        @DisplayName("allows ordering the exact remaining stock")
        void allowsExactStock() {
            ProductEntitiy stocked = product(3);
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L)).thenReturn(Optional.of(stocked));
            echoOrderSave();

            orderService.placeOrder(new PlaceOrderRequest(1L, 1L, 3));

            assertThat(stocked.getStock()).isZero();
        }

        @Test
        @DisplayName("is rejected when stock is insufficient, and nothing is written")
        void rejectsInsufficientStock() {
            ProductEntitiy stocked = product(2);
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L)).thenReturn(Optional.of(stocked));

            assertThatThrownBy(() -> orderService.placeOrder(new PlaceOrderRequest(1L, 1L, 5)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("2 available")
                    .hasMessageContaining("5 requested");

            assertThat(stocked.getStock()).isEqualTo(2);
            verify(orderRepo, never()).save(any(OrderEntity.class));
        }

        @Test
        @DisplayName("is rejected when the product does not exist or has been deleted")
        void rejectsMissingProduct() {
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.placeOrder(new PlaceOrderRequest(1L, 99L, 1)))
                    .isInstanceOf(NotFoundException.class);

            verify(orderRepo, never()).save(any(OrderEntity.class));
        }

        @Test
        @DisplayName("treats a product with no stock value as out of stock")
        void treatsNullStockAsZero() {
            ProductEntitiy stocked = product(0);
            stocked.setStock(null);
            when(productRepo.findByIdAndDeletedAtIsNullForUpdate(1L)).thenReturn(Optional.of(stocked));

            assertThatThrownBy(() -> orderService.placeOrder(new PlaceOrderRequest(1L, 1L, 1)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("0 available");
        }
    }

    @Nested
    @DisplayName("cancelling an order")
    class CancelOrder {

        @Test
        @DisplayName("marks the order cancelled and returns the stock to inventory")
        void restoresStock() {
            ProductEntitiy stocked = product(7);
            when(orderRepo.findByIdForUpdate(7L)).thenReturn(Optional.of(order(OrderStatus.CREATED, 3, stocked)));
            when(productRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(stocked));
            echoOrderSave();

            OrderResponse response = orderService.cancelOrder(7L);

            assertThat(response.status()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(stocked.getStock()).isEqualTo(10);
        }

        @Test
        @DisplayName("is rejected for an order that is already cancelled")
        void rejectsDoubleCancel() {
            ProductEntitiy stocked = product(7);
            when(orderRepo.findByIdForUpdate(7L))
                    .thenReturn(Optional.of(order(OrderStatus.CANCELLED, 3, stocked)));

            assertThatThrownBy(() -> orderService.cancelOrder(7L))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("CANCELLED");

            assertThat(stocked.getStock()).isEqualTo(7);
            verify(orderRepo, never()).save(any(OrderEntity.class));
        }

        @Test
        @DisplayName("still succeeds when the product has since been deleted")
        void survivesDeletedProduct() {
            when(orderRepo.findByIdForUpdate(7L))
                    .thenReturn(Optional.of(order(OrderStatus.CREATED, 3, product(0))));
            when(productRepo.findByIdForUpdate(1L)).thenReturn(Optional.empty());
            echoOrderSave();

            assertThat(orderService.cancelOrder(7L).status()).isEqualTo(OrderStatus.CANCELLED);
        }

        @Test
        @DisplayName("a missing order is reported as not found")
        void missingOrderIsNotFound() {
            when(orderRepo.findByIdForUpdate(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.cancelOrder(99L))
                    .isInstanceOf(NotFoundException.class);
        }
    }

    @Nested
    @DisplayName("reading orders")
    class ReadOrders {

        @Test
        @DisplayName("filters by user when a user id is supplied")
        void filtersByUser() {
            when(orderRepo.findByUserIdOrderByCreatedAtDesc(1L))
                    .thenReturn(List.of(order(OrderStatus.CREATED, 1, product(5))));

            assertThat(orderService.listOrders(1L)).hasSize(1);
            verify(orderRepo, never()).findAllByOrderByCreatedAtDesc();
        }

        @Test
        @DisplayName("returns every order when no user id is supplied")
        void listsAllWithoutUser() {
            when(orderRepo.findAllByOrderByCreatedAtDesc())
                    .thenReturn(List.of(order(OrderStatus.CREATED, 1, product(5))));

            assertThat(orderService.listOrders(null)).hasSize(1);
        }

        @Test
        @DisplayName("a missing order is reported as not found")
        void missingOrderIsNotFound() {
            when(orderRepo.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> orderService.getOrder(99L))
                    .isInstanceOf(NotFoundException.class);
        }
    }
}
