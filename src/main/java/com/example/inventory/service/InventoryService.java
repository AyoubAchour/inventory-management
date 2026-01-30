package com.example.inventory.service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.inventory.domain.InventoryBalance;
import com.example.inventory.domain.InventoryTransaction;
import com.example.inventory.domain.InventoryTransactionType;
import com.example.inventory.domain.Location;
import com.example.inventory.domain.Lot;
import com.example.inventory.domain.Product;
import com.example.inventory.repo.InventoryBalanceRepository;
import com.example.inventory.repo.InventoryTransactionRepository;
import com.example.inventory.repo.LocationRepository;
import com.example.inventory.repo.LotRepository;
import com.example.inventory.repo.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final ProductRepository products;
    private final LocationRepository locations;
    private final LotRepository lots;
    private final InventoryBalanceRepository balances;
    private final InventoryTransactionRepository txRepo;

    public InventoryService(ProductRepository products,
                            LocationRepository locations,
                            LotRepository lots,
                            InventoryBalanceRepository balances,
                            InventoryTransactionRepository txRepo) {
        this.products = products;
        this.locations = locations;
        this.lots = lots;
        this.balances = balances;
        this.txRepo = txRepo;
    }

    @Transactional
    public void receive(String sku, String locationCode, String lotNo, int qty, String actor) {
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be > 0");
        Product product = products.findBySku(sku).orElseThrow(() -> new IllegalArgumentException("Unknown SKU"));
        Location location = locations.findByCode(locationCode).orElseThrow(() -> new IllegalArgumentException("Unknown location"));
        Lot lot = lots.findByProductAndLotNo(product, lotNo).orElseGet(() -> lots.save(new Lot(product, lotNo, null)));
        InventoryBalance balance = balances.findByProductAndLocationAndLot(product, location, lot)
            .orElseGet(() -> balances.save(new InventoryBalance(product, location, lot, 0)));
        int oldQty = balance.getOnHand();
        balance.setOnHand(balance.getOnHand() + qty);
        balances.save(balance);
        txRepo.save(new InventoryTransaction(InventoryTransactionType.RECEIPT, product, location, lot, qty, actor));
        log.info("AUDIT [RECEIVE] actor={} sku={} location={} lot={} qty={} oldBalance={} newBalance={}", 
            actor, sku, locationCode, lotNo, qty, oldQty, balance.getOnHand());
        maybeLogLowStock(product);
    }

    @Transactional
    public void ship(String sku, String locationCode, int qty, String actor) {
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be > 0");
        Product product = products.findBySku(sku).orElseThrow(() -> new IllegalArgumentException("Unknown SKU"));
        Location location = locations.findByCode(locationCode).orElseThrow(() -> new IllegalArgumentException("Unknown location"));

        List<InventoryBalance> fifo = new ArrayList<>(
            balances.findByProductAndLocationOrderByLotCreatedAtAsc(product, location)
        );
        int total = fifo.stream().mapToInt(InventoryBalance::getOnHand).sum();
        if (total < qty) throw new IllegalArgumentException("Insufficient stock");

        int remaining = qty;
        List<String> lotsUsed = new ArrayList<>();
        for (InventoryBalance b : fifo) {
            if (remaining == 0) break;
            int take = Math.min(remaining, b.getOnHand());
            if (take > 0) {
                b.setOnHand(b.getOnHand() - take);
                balances.save(b);
                txRepo.save(new InventoryTransaction(InventoryTransactionType.SHIPMENT, b.getProduct(), b.getLocation(), b.getLot(), take, actor));
                lotsUsed.add(b.getLot().getLotNo() + ":" + take);
                remaining -= take;
            }
        }
        log.info("AUDIT [SHIP] actor={} sku={} location={} qty={} lotsUsed={}", 
            actor, sku, locationCode, qty, String.join(", ", lotsUsed));
        maybeLogLowStock(product);
    }

    @Transactional
    public void adjust(String sku, String locationCode, String lotNo, int delta, String actor) {
        if (delta == 0) return;
        Product product = products.findBySku(sku).orElseThrow(() -> new IllegalArgumentException("Unknown SKU"));
        Location location = locations.findByCode(locationCode).orElseThrow(() -> new IllegalArgumentException("Unknown location"));
        Lot lot = lots.findByProductAndLotNo(product, lotNo).orElseGet(() -> lots.save(new Lot(product, lotNo, null)));
        InventoryBalance balance = balances.findByProductAndLocationAndLot(product, location, lot)
            .orElseGet(() -> balances.save(new InventoryBalance(product, location, lot, 0)));
        int oldQty = balance.getOnHand();
        int newQty = balance.getOnHand() + delta;
        if (newQty < 0) throw new IllegalArgumentException("Adjustment would make stock negative");
        balance.setOnHand(newQty);
        balances.save(balance);
        txRepo.save(new InventoryTransaction(InventoryTransactionType.ADJUSTMENT, product, location, lot, delta, actor));
        log.info("AUDIT [ADJUST] actor={} sku={} location={} lot={} delta={} oldBalance={} newBalance={}", 
            actor, sku, locationCode, lotNo, delta, oldQty, newQty);
        maybeLogLowStock(product);
    }

    @Transactional(readOnly = true)
    public List<BalanceView> listBalances() {
        return balances.findAll().stream().map(b -> new BalanceView(
            b.getProduct().getSku(),
            b.getProduct().getName(),
            b.getLocation().getCode(),
            b.getLot().getLotNo(),
            b.getOnHand()
        )).toList();
    }

    public record BalanceView(String sku, String name, String locationCode, String lotNo, int onHand) {}

    @Transactional(readOnly = true)
    public List<ProductSummary> listProductSummaries() {
        return products.findAll().stream().map(p -> {
            int total = totalOnHand(p);
            boolean low = total <= p.getReorderPoint();
            return new ProductSummary(p.getSku(), p.getName(), total, p.getReorderPoint(), low);
        }).collect(Collectors.toList());
    }

    public record ProductSummary(String sku, String name, int totalOnHand, int reorderPoint, boolean lowStock) {}

    private int totalOnHand(Product product) {
        return balances.findByProduct(product).stream().mapToInt(InventoryBalance::getOnHand).sum();
    }

    private void maybeLogLowStock(Product product) {
        int total = totalOnHand(product);
        if (total <= product.getReorderPoint()) {
            log.warn("LOW STOCK sku={} total={} reorderPoint={}", product.getSku(), total, product.getReorderPoint());
        }
    }

    @Transactional(readOnly = true)
    public List<TransactionView> searchTransactions(InventoryTransactionType type,
                                                    String sku,
                                                    String location,
                                                    Instant fromTs,
                                                    Instant toTs) {
        return txRepo.search(type, blankToNull(sku), blankToNull(location), fromTs, toTs)
            .stream()
            .map(t -> new TransactionView(
                t.getCreatedAt().toString(),
                t.getType().name(),
                t.getProduct().getSku(),
                t.getProduct().getName(),
                t.getLocation().getCode(),
                t.getLot().getLotNo(),
                t.getQuantity(),
                t.getActor()
            ))
            .toList();
    }

    private String blankToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    public record TransactionView(String createdAt, String type, String sku, String name,
                                  String location, String lot, int qty, String actor) {}
}
