package com.ecommerce.orderservice.client;

import com.ecommerce.orderservice.dto.ReservationRequest;
import com.ecommerce.orderservice.service.InternalTokenService;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class InventoryClient {

    private final RestClient restClient;

    private final InternalTokenService tokenService;

    public InventoryClient(
            @LoadBalanced RestClient.Builder builder,
            InternalTokenService tokenService) {

        this.restClient = builder.clone()
                .baseUrl("http://inventory-service")
                .build();

        this.tokenService = tokenService;
    }

    public void reserveStock(ReservationRequest request) {

        restClient.post()
                .uri("/api/v1/inventory/reserve")

                .headers(headers -> headers.setBearerAuth(
                        tokenService.generateToken()
                ))

                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    public void releaseStock(Long orderId, Long productId) {

        restClient.post()

                .uri("/api/v1/inventory/release/{orderId}/{productId}",
                        orderId, productId)

                .headers(headers -> headers.setBearerAuth(
                        tokenService.generateToken()
                ))

                .retrieve()
                .toBodilessEntity();
    }
}