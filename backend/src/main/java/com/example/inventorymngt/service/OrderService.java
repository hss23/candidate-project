package com.example.inventorymngt.service;

import com.example.inventorymngt.dto.OrderResponse;
import com.example.inventorymngt.dto.PlaceOrderRequest;
import com.example.inventorymngt.entity.OrderEntity;
import com.example.inventorymngt.entity.OrderRepo;
import com.example.inventorymngt.entity.OrderStatus;
import com.example.inventorymngt.entity.ProductEntitiy;
import com.example.inventorymngt.entity.ProductRepo;
import com.example.inventorymngt.exception.BusinessRuleException;
import com.example.inventorymngt.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class OrderService {

    private final OrderRepo orderRepo;
    private final ProductRepo productRepo;

    public OrderService(OrderRepo orderRepo, ProductRepo productRepo) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
    }

    // Placing an order deducts stock, so it reads the product under a row level write lock:
    // without it two customers ordering the last unit at the same time would both succeed.
    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        ProductEntitiy product = productRepo.findByIdAndDeletedAtIsNullForUpdate(request.productId())
                .orElseThrow(() -> NotFoundException.product(request.productId()));

        int quantity = request.quantity();
        int available = product.getStock() == null ? 0 : product.getStock();
        if (available < quantity) {
            throw new BusinessRuleException(
                    "Insufficient stock for " + product.getName() + ": "
                            + available + " available, " + quantity + " requested");
        }
        product.setStock(available - quantity);
        productRepo.save(product);

        BigDecimal unitPrice = toMoney(product.getPrice());
        OrderEntity order = new OrderEntity();
        order.setStatus(OrderStatus.CREATED);
        order.setUserId(request.userId());
        order.setProduct(product);
        order.setProductName(product.getName());
        order.setQuantity(quantity);
        order.setUnitPrice(unitPrice);
        order.setTotalAmount(unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP));

        return OrderResponse.from(orderRepo.save(order));
    }

    @Transactional
    public OrderResponse cancelOrder(Long id) {
        OrderEntity order = orderRepo.findByIdForUpdate(id)
                .orElseThrow(() -> NotFoundException.order(id));

        if (order.getStatus() != OrderStatus.CREATED) {
            throw new BusinessRuleException(
                    "Order " + id + " is already " + order.getStatus() + " and cannot be cancelled");
        }

        // Restore the reserved stock. The lookup ignores the soft delete flag on purpose so that
        // cancelling an order for a deleted product still balances the books.
        productRepo.findByIdForUpdate(order.getProduct().getId()).ifPresent(product -> {
            int current = product.getStock() == null ? 0 : product.getStock();
            product.setStock(current + order.getQuantity());
            productRepo.save(product);
        });

        order.setStatus(OrderStatus.CANCELLED);
        return OrderResponse.from(orderRepo.save(order));
    }

    // userId is optional: the storefront passes the current user to get their own order history,
    // while omitting it lists every order.
    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders(Long userId) {
        List<OrderEntity> orders = userId == null
                ? orderRepo.findAllByOrderByCreatedAtDesc()
                : orderRepo.findByUserIdOrderByCreatedAtDesc(userId);
        return orders.stream().map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        return orderRepo.findById(id)
                .map(OrderResponse::from)
                .orElseThrow(() -> NotFoundException.order(id));
    }

    private static BigDecimal toMoney(Double value) {
        return BigDecimal.valueOf(value == null ? 0d : value).setScale(2, RoundingMode.HALF_UP);
    }
}
