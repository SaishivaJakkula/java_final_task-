package com.example.shipment.repository;

import com.example.shipment.entity.TrackingEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {

    List<TrackingEvent> findByShipment_IdOrderByEventTimeAscIdAsc(Long shipmentId);
}
