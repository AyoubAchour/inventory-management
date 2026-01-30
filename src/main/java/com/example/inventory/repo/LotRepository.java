package com.example.inventory.repo;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.inventory.domain.Lot;
import com.example.inventory.domain.Product;

public interface LotRepository extends JpaRepository<Lot, Long> {
    Optional<Lot> findByProductAndLotNo(Product product, String lotNo);
}
