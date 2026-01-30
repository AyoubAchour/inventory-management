package com.example.inventory.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.inventory.domain.InventoryBalance;
import com.example.inventory.domain.Location;
import com.example.inventory.domain.Lot;
import com.example.inventory.domain.Product;

public interface InventoryBalanceRepository extends JpaRepository<InventoryBalance, Long> {

    Optional<InventoryBalance> findByProductAndLocationAndLot(Product product, Location location, Lot lot);

    @Query("select b from InventoryBalance b join b.lot l where b.product = :product and b.location = :location order by l.createdAt asc")
    List<InventoryBalance> findByProductAndLocationOrderByLotCreatedAtAsc(@Param("product") Product product,
                                                                          @Param("location") Location location);

    List<InventoryBalance> findByProduct(Product product);
}
