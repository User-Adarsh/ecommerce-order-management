package com.ecommerce.inventoryservice.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "inventory")
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id",
            nullable = false,
            unique = true)
    private Long productId;

    @Column(nullable = false)
    private int quantity;

    protected Inventory() {
    }

    public Inventory(Long productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void addStock(int amount) {

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be positive"
            );
        }

        this.quantity = Math.addExact(this.quantity, amount);
    }

    public void reserveStock(int amount) {

        if (amount <= 0 || quantity < amount) {
            throw new IllegalArgumentException(
                    "Invalid reservation quantity"
            );
        }

        this.quantity -= amount;
    }
}