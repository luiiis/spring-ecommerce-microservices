package com.ecommerce.payments.listener;

import com.ecommerce.payments.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);
    private final PaymentService paymentService;

    public OrderEventListener(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @KafkaListener(topics = "order-events", groupId = "payment-group")
    public void handleOrderCreated(Map<String, Object> event) {
        Long orderId = ((Number) event.get("orderId")).longValue();
        BigDecimal total = new BigDecimal(event.get("total").toString());

        log.info("Evento recibido - Procesando pago para orden: {}", orderId);
        paymentService.processPayment(orderId, total);
        log.info("Pago completado para orden: {}", orderId);
    }
}
