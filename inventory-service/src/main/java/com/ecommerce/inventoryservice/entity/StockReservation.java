package com.ecommerce.inventoryservice.entity;

import jakarta.persistence.*;

@Entity
@Table(
        name = "stock_reservations",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"order_id", "product_id"}
        )
)
public class StockReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    public enum Status {
        RESERVED,
        RELEASED
    }

    protected StockReservation() {
    }

    public StockReservation(
            Long orderId,
            Long productId,
            int quantity) {

        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.status = Status.RESERVED;
    }

    public int getQuantity() {
        return quantity;
    }

    public Status getStatus() {
        return status;
    }

    public void release() {
        this.status = Status.RELEASED;
    }
}