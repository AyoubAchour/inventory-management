package com.example.inventory.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.example.inventory.domain.Location;
import com.example.inventory.domain.Product;
import com.example.inventory.repo.InventoryBalanceRepository;
import com.example.inventory.repo.LocationRepository;
import com.example.inventory.repo.ProductRepository;
import com.example.inventory.service.InventoryService;

@Component
@Profile("dev")
public class DevDataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final InventoryBalanceRepository balanceRepository;
    private final InventoryService inventoryService;

    public DevDataInitializer(ProductRepository productRepository,
                              LocationRepository locationRepository,
                              InventoryBalanceRepository balanceRepository,
                              InventoryService inventoryService) {
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.balanceRepository = balanceRepository;
        this.inventoryService = inventoryService;
    }

    @Override
    public void run(String... args) throws Exception {
        if (productRepository.count() == 0) {
            productRepository.saveAll(List.of(
                new Product("SKU-001", "Widget A", 10),
                new Product("SKU-002", "Widget B", 20)
            ));
        }
        if (locationRepository.count() == 0) {
            locationRepository.saveAll(List.of(
                new Location("A1"),
                new Location("A2")
            ));
        }
        if (balanceRepository.count() == 0) {
            // Seed some starting stock via the service
            inventoryService.receive("SKU-001", "A1", "L1", 50, "seed");
            inventoryService.receive("SKU-001", "A2", "L2", 30, "seed");
            inventoryService.receive("SKU-002", "A1", "L1", 25, "seed");
        }
    }
}
