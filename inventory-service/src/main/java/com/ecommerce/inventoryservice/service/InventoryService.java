package com.ecommerce.inventoryservice.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.ecommerce.inventoryservice.dto.*;
import com.ecommerce.inventoryservice.entity.Inventory;
import com.ecommerce.inventoryservice.entity.StockReservation;
import com.ecommerce.inventoryservice.repository.InventoryRepository;
import com.ecommerce.inventoryservice.repository.StockReservationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    private final StockReservationRepository reservationRepository;

    public InventoryService(
            InventoryRepository inventoryRepository,
            StockReservationRepository reservationRepository) {

        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
    }

    // Initialize inventory
    @Transactional
    public InventoryResponse createInventory(
            InventoryRequest request) {

        if (inventoryRepository.existsByProductId(
                request.productId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inventory already exists for this product"
            );
        }

        Inventory inventory = new Inventory(
                request.productId(),
                request.quantity()
        );

        return mapToResponse(
                inventoryRepository.save(inventory)
        );
    }

    // Get inventory details
    public InventoryResponse getInventory(Long productId) {

        Inventory inventory = inventoryRepository
                .findByProductId(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inventory not found for product: " + productId
                ));

        return mapToResponse(inventory);
    }

    // Check stock availability
    public boolean isAvailable(Long productId, int quantity) {

        if (quantity <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity must be greater than zero"
            );
        }

        return inventoryRepository.findByProductId(productId)
                .map(inventory -> inventory.getQuantity() >= quantity)
                .orElse(false);
    }

    // Add new stock
    @Transactional
    public InventoryResponse addStock(
            Long productId,
            StockRequest request) {

        Inventory inventory = getLockedInventory(productId);

        inventory.addStock(request.quantity());

        return mapToResponse(inventory);
    }

    // Reserve stock for an order
    @Transactional
    public InventoryResponse reserveStock(
            ReservationRequest request) {

        Inventory inventory =
                getLockedInventory(request.productId());

        Optional<StockReservation> existingReservation =
                reservationRepository.findByOrderIdAndProductId(
                        request.orderId(),
                        request.productId()
                );

        if (existingReservation.isPresent()) {

            StockReservation existing =
                    existingReservation.get();

            if (existing.getStatus()
                    == StockReservation.Status.RELEASED) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Reservation has already been released"
                );
            }

            if (existing.getQuantity() != request.quantity()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Order already reserved a different quantity"
                );
            }

            return mapToResponse(inventory);
        }

        if (inventory.getQuantity() < request.quantity()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Insufficient stock. Available quantity: "
                            + inventory.getQuantity()
            );
        }

        inventory.reserveStock(request.quantity());

        StockReservation reservation = new StockReservation(
                request.orderId(),
                request.productId(),
                request.quantity()
        );

        reservationRepository.save(reservation);

        return mapToResponse(inventory);
    }

    // Release stock during order cancellation
    @Transactional
    public InventoryResponse releaseStock(
            Long orderId,
            Long productId) {

        Inventory inventory = getLockedInventory(productId);

        StockReservation reservation = reservationRepository
                .findByOrderIdAndProductId(orderId, productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reservation not found"
                ));

        if (reservation.getStatus()
                == StockReservation.Status.RELEASED) {

            return mapToResponse(inventory);
        }

        inventory.addStock(reservation.getQuantity());

        reservation.release();

        return mapToResponse(inventory);
    }

    // Fetch inventory with database lock
    private Inventory getLockedInventory(Long productId) {

        return inventoryRepository
                .findByProductIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inventory not found for product: " + productId
                ));
    }

    // Entity to DTO conversion
    private InventoryResponse mapToResponse(
            Inventory inventory) {

        return new InventoryResponse(
                inventory.getId(),
                inventory.getProductId(),
                inventory.getQuantity(),
                inventory.getQuantity() > 0
        );
    }

    @Transactional
    public List<InventoryResponse> reserveBatch(
            BatchReservationRequest request) {

        Set<Long> productIds = new HashSet<>();

        // Reject repeated products within the same request
        for (ReservationItem item : request.items()) {

            if (!productIds.add(item.productId())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate product ID: " + item.productId()
                );
            }
        }

        // Acquire inventory locks in a consistent order
        List<ReservationItem> sortedItems = request.items()
                .stream()
                .sorted(Comparator.comparing(
                        ReservationItem::productId
                ))
                .toList();

        List<InventoryResponse> responses = new ArrayList<>();

        for (ReservationItem item : sortedItems) {

            ReservationRequest reservationRequest =
                    new ReservationRequest(
                            request.orderId(),
                            item.productId(),
                            item.quantity()
                    );

            InventoryResponse response =
                    reserveStock(reservationRequest);

            responses.add(response);
        }

        return responses;
    }

    @Transactional
    public List<InventoryResponse> releaseBatch(
            BatchReleaseRequest request) {

        Set<Long> uniqueProductIds =
                new HashSet<>(request.productIds());

        if (uniqueProductIds.size()
                != request.productIds().size()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate product IDs are not allowed"
            );
        }

        List<Long> sortedProductIds = request.productIds()
                .stream()
                .sorted()
                .toList();

        List<InventoryResponse> responses = new ArrayList<>();

        for (Long productId : sortedProductIds) {

            InventoryResponse response = releaseStock(
                    request.orderId(),
                    productId
            );

            responses.add(response);
        }

        return responses;
    }
}