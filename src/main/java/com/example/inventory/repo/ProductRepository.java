package com.example.inventory.repo;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.inventory.domain.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySku(String sku);
}
