package com.ecommerce.orders.event;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        BigDecimal total,
        Instant timestamp
) {}
