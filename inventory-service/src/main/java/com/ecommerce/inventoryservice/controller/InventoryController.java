package com.ecommerce.inventoryservice.controller;

import com.ecommerce.inventoryservice.dto.*;
import com.ecommerce.inventoryservice.service.InventoryService;

import jakarta.validation.Valid;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(
            InventoryService inventoryService) {

        this.inventoryService = inventoryService;
    }

    // Initialize inventory
    @PostMapping
    public ResponseEntity<InventoryResponse> createInventory(
            @Valid @RequestBody InventoryRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(inventoryService.createInventory(request));
    }

    // Get inventory
    @GetMapping("/{productId}")
    public ResponseEntity<InventoryResponse> getInventory(
            @PathVariable("productId") Long productId) {

        return ResponseEntity.ok(
                inventoryService.getInventory(productId)
        );
    }

    // Check available stock
    @GetMapping("/{productId}/availability")
    public ResponseEntity<Map<String, Boolean>> checkAvailability(
            @PathVariable("productId") Long productId,
            @RequestParam("quantity") int quantity) {

        boolean available = inventoryService.isAvailable(
                productId, quantity
        );

        return ResponseEntity.ok(
                Map.of("available", available)
        );
    }

    // Add new stock
    @PostMapping("/{productId}/stock")
    public ResponseEntity<InventoryResponse> addStock(
            @PathVariable("productId") Long productId,
            @Valid @RequestBody StockRequest request) {

        return ResponseEntity.ok(
                inventoryService.addStock(productId, request)
        );
    }

    // Reserve stock
    @PostMapping("/reserve")
    public ResponseEntity<InventoryResponse> reserveStock(
            @Valid @RequestBody ReservationRequest request) {

        return ResponseEntity.ok(
                inventoryService.reserveStock(request)
        );
    }

    // Release reserved stock
    @PostMapping("/release/{orderId}/{productId}")
    public ResponseEntity<InventoryResponse> releaseStock(
            @PathVariable("orderId") Long orderId,
            @PathVariable("productId") Long productId) {

        return ResponseEntity.ok(
                inventoryService.releaseStock(orderId, productId)
        );
    }

    @PostMapping("/reserve/batch")
    public ResponseEntity<List<InventoryResponse>> reserveBatch(
            @Valid @RequestBody BatchReservationRequest request) {

        return ResponseEntity.ok(
                inventoryService.reserveBatch(request)
        );
    }

    @PostMapping("/release/batch")
    public ResponseEntity<List<InventoryResponse>> releaseBatch(
            @Valid @RequestBody BatchReleaseRequest request) {

        return ResponseEntity.ok(
                inventoryService.releaseBatch(request)
        );
    }
}