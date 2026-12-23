package com.ecommerce.orderservice.client;

import com.ecommerce.orderservice.dto.ReservationRequest;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;

@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(@LoadBalanced RestClient.Builder builder) {

        this.restClient = builder.clone()
                .baseUrl("http://inventory-service")
                .build();
    }

    public void reserveStock(ReservationRequest request) {

        restClient.post()
                .uri("/api/v1/inventory/reserve")
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    public void releaseStock(Long orderId, Long productId) {

        restClient.post()
                .uri("/api/v1/inventory/release/{orderId}/{productId}",
                        orderId, productId)
                .retrieve()
                .toBodilessEntity();
    }
}