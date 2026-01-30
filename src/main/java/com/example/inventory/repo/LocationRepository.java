package com.example.inventory.repo;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.inventory.domain.Location;

public interface LocationRepository extends JpaRepository<Location, Long> {
    Optional<Location> findByCode(String code);
}
