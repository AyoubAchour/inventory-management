package com.example.inventory.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.example.inventory.domain.InventoryTransaction;
import com.example.inventory.domain.InventoryTransactionType;
import java.time.Instant;
import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    @Query("""
        select t from InventoryTransaction t
        join fetch t.product p
        join fetch t.location loc
        join fetch t.lot l
        where (:type is null or t.type = :type)
          and (:sku is null or p.sku = :sku)
          and (:location is null or loc.code = :location)
          and (:fromTs is null or t.createdAt >= :fromTs)
          and (:toTs is null or t.createdAt <= :toTs)
        order by t.createdAt desc
    """)
    List<InventoryTransaction> search(
        @Param("type") InventoryTransactionType type,
        @Param("sku") String sku,
        @Param("location") String location,
        @Param("fromTs") Instant fromTs,
        @Param("toTs") Instant toTs
    );
}
