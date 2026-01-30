package com.example.inventory.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "inventory_transactions")
public class InventoryTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private InventoryTransactionType type;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Product product;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Location location;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Lot lot;

    @Column(nullable = false)
    private int quantity;

    @Column(length = 64)
    private String actor;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = Instant.now();
    }

    public InventoryTransaction() {}

    public InventoryTransaction(InventoryTransactionType type, Product product, Location location, Lot lot, int quantity, String actor) {
        this.type = type;
        this.product = product;
        this.location = location;
        this.lot = lot;
        this.quantity = quantity;
        this.actor = actor;
    }

    public Long getId() { return id; }
    public InventoryTransactionType getType() { return type; }
    public Product getProduct() { return product; }
    public Location getLocation() { return location; }
    public Lot getLot() { return lot; }
    public int getQuantity() { return quantity; }
    public String getActor() { return actor; }
    public Instant getCreatedAt() { return createdAt; }
}
