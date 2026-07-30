package com.ecommerce.orders.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CreateOrderRequest(
        @NotNull(message = "userId es obligatorio")
        Long userId,

        @NotEmpty(message = "Debe incluir al menos un item")
        @Valid
        List<OrderItemRequest> items
) {}
