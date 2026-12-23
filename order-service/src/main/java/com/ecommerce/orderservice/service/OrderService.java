package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.client.InventoryClient;
import com.ecommerce.orderservice.client.ProductClient;

import com.ecommerce.orderservice.dto.*;

import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.entity.OrderStatus;

import com.ecommerce.orderservice.repository.OrderRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    private final ProductClient productClient;

    private final InventoryClient inventoryClient;

    public OrderService(
            OrderRepository orderRepository,
            ProductClient productClient,
            InventoryClient inventoryClient) {

        this.orderRepository = orderRepository;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
    }

    // Create a new order
    public OrderResponse createOrder(OrderRequest request) {

        // Step 1: Fetch actual product details
        ProductResponse product =
                productClient.getProduct(request.productId());

        // Step 2: Create a pending order
        Order order = new Order(
                getCurrentUserId(),
                product.id(),
                product.name(),
                request.quantity(),
                product.price()
        );

        // Step 3: Persist order and generate ID
        Order savedOrder = orderRepository.save(order);

        // Step 4: Reserve inventory
        return processReservation(savedOrder);
    }

    private OrderResponse processReservation(Order order) {

        ReservationRequest reservationRequest =
                new ReservationRequest(
                        order.getId(),
                        order.getProductId(),
                        order.getQuantity()
                );

        try {

            inventoryClient.reserveStock(reservationRequest);

        } catch (RestClientResponseException ex) {

            int status = ex.getStatusCode().value();

            if (status == 409 || status == 404) {

                order.fail();

                orderRepository.save(order);

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Stock reservation rejected. Order ID: "
                                + order.getId()
                );
            }

            throw pendingOrderException(order.getId());

        } catch (RestClientException | IllegalStateException ex) {

            throw pendingOrderException(order.getId());
        }

        order.confirm();

        return mapToResponse(orderRepository.save(order));
    }

    // Retry a pending order
    public OrderResponse retryOrder(Long orderId) {

        Order order = findOrderById(orderId);

        if (order.getStatus() != OrderStatus.PENDING) {

            return mapToResponse(order);
        }

        return processReservation(order);
    }

    // Fetch order by ID
    public OrderResponse getOrderById(Long orderId) {

        return mapToResponse(findOrderById(orderId));
    }

    // Fetch customer orders
    public List<OrderResponse> getCustomerOrders(
            Long customerId) {

        validateOwnership(customerId);

        return orderRepository
                .findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private Order findOrderById(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found: " + orderId
                ));

        validateOwnership(order.getCustomerId());

        return order;
    }

    private ResponseStatusException pendingOrderException(
            Long orderId) {

        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Reservation could not be confirmed. "
                        + "Order remains pending. Order ID: "
                        + orderId
        );
    }

    private OrderResponse mapToResponse(Order order) {

        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getProductId(),
                order.getProductName(),
                order.getQuantity(),
                order.getUnitPrice(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }

    public OrderResponse cancelOrder(Long orderId) {

        Order order = findOrderById(orderId);

        // Prevent duplicate cancellation
        if (order.getStatus() == OrderStatus.CANCELLED) {

            return mapToResponse(order);
        }

        // Only confirmed orders can be cancelled
        if (order.getStatus() != OrderStatus.CONFIRMED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only confirmed orders can be cancelled"
            );
        }

        try {

            inventoryClient.releaseStock(
                    order.getId(),
                    order.getProductId()
            );

        } catch (RestClientException | IllegalStateException ex) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to confirm stock release. Please retry cancellation"
            );
        }

        order.cancel();

        return mapToResponse(orderRepository.save(order));
    }

    private Jwt getCurrentUser() {

        return (Jwt) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();
    }

    private Long getCurrentUserId() {

        return Long.valueOf(
                getCurrentUser().getSubject()
        );
    }

    private boolean isAdmin() {

        return "ADMIN".equals(
                getCurrentUser().getClaimAsString("role")
        );
    }

    private void validateOwnership(Long customerId) {

        if (!isAdmin()
                && !getCurrentUserId().equals(customerId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied"
            );
        }
    }
}