package com.example.shipment.repository;

import com.example.shipment.entity.Hub;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HubRepository extends JpaRepository<Hub, Long> {

    boolean existsByNameIgnoreCase(String name);
}
