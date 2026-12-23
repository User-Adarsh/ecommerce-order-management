package com.ecommerce.orderservice.client;

import com.ecommerce.orderservice.dto.ProductResponse;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(
            @LoadBalanced RestClient.Builder builder) {

        this.restClient = builder.clone()
                .baseUrl("http://product-service")
                .build();
    }

    public ProductResponse getProduct(Long productId) {

        // Retrieve JWT during authenticated request
        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null ||
                !(authentication.getPrincipal() instanceof Jwt jwt)) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
            );
        }

        try {

            ProductResponse product = restClient.get()

                    .uri("/api/v1/products/{id}", productId)

                    .headers(headers ->
                            headers.setBearerAuth(jwt.getTokenValue())
                    )

                    .retrieve()
                    .body(ProductResponse.class);

            if (product == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Product Service returned an empty response"
                );
            }

            return product;

        } catch (RestClientResponseException ex) {

            if (ex.getStatusCode().value() == 404) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Product not found: " + productId
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to retrieve product details"
            );

        } catch (RestClientException | IllegalStateException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Product Service is unavailable"
            );
        }
    }
}