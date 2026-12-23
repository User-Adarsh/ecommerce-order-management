package com.ecommerce.orderservice.dto;

import com.ecommerce.orderservice.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(

        Long id,

        Long customerId,

        Long productId,

        String productName,

        int quantity,

        BigDecimal unitPrice,

        BigDecimal totalAmount,

        OrderStatus status,

        LocalDateTime createdAt

) {
}