package com.example.inventory.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "inventory_balances", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"product_id", "location_id", "lot_id"})
})
public class InventoryBalance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Product product;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Location location;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Lot lot;

    @Column(nullable = false)
    private int onHand;

    @Version
    private long version;

    public InventoryBalance() {}

    public InventoryBalance(Product product, Location location, Lot lot, int onHand) {
        this.product = product;
        this.location = location;
        this.lot = lot;
        this.onHand = onHand;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public Location getLocation() { return location; }
    public Lot getLot() { return lot; }
    public int getOnHand() { return onHand; }
    public void setOnHand(int onHand) { this.onHand = onHand; }
    public long getVersion() { return version; }
}
