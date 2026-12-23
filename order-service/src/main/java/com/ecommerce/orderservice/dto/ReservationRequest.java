package com.ecommerce.orderservice.dto;

public record ReservationRequest(

        Long orderId,

        Long productId,

        Integer quantity

) {
}