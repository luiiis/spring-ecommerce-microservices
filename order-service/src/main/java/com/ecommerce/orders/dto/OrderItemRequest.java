package com.ecommerce.orders.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record OrderItemRequest(
        @NotBlank(message = "productName es obligatorio")
        String productName,

        @Positive(message = "quantity debe ser positivo")
        int quantity,

        @Positive(message = "unitPrice debe ser positivo")
        BigDecimal unitPrice
) {}
