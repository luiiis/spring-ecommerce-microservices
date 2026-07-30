package com.ecommerce.orders.dto;

import com.ecommerce.orders.model.Order;
import com.ecommerce.orders.model.OrderItem;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        Long userId,
        List<ItemResponse> items,
        String status,
        BigDecimal total,
        Instant createdAt
) {
    public record ItemResponse(String productName, int quantity, BigDecimal unitPrice) {}

    public static OrderResponse from(Order order) {
        List<ItemResponse> items = order.getItems().stream()
                .map(i -> new ItemResponse(i.getProductName(), i.getQuantity(), i.getUnitPrice()))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getUserId(),
                items,
                order.getStatus().name(),
                order.getTotal(),
                order.getCreatedAt()
        );
    }
}
