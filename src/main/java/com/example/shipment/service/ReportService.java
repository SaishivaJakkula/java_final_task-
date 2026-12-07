package com.example.shipment.service;

import com.example.shipment.config.AsyncConfig;
import com.example.shipment.dto.report.CityDeliveryCount;
import com.example.shipment.dto.report.DelayedShipmentResponse;
import com.example.shipment.dto.report.StatusCount;
import com.example.shipment.dto.report.VehicleLoadResponse;
import com.example.shipment.entity.Shipment;
import com.example.shipment.entity.ShipmentStatus;
import com.example.shipment.repository.ShipmentRepository;
import com.example.shipment.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Each report runs on the report thread pool in its own read-only transaction.
 * Aggregation is done by the database (GROUP BY), not by loading every row into memory.
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final ShipmentRepository shipments;
    private final VehicleRepository vehicles;
    private final Clock clock;

    /** Highest priority first; within a priority, heaviest first. */
    public static final Comparator<Shipment> BY_PRIORITY_THEN_WEIGHT =
            Comparator.comparing(Shipment::getPriority, Comparator.reverseOrder())
                    .thenComparing(Shipment::getWeightKg, Comparator.reverseOrder());

    /** Shipments past their expected delivery time and not yet delivered or failed, most urgent first. */
    @Async(AsyncConfig.REPORT_EXECUTOR)
    @Transactional(readOnly = true)
    public CompletableFuture<List<DelayedShipmentResponse>> delayedShipments() {
        Instant now = clock.instant();
        List<DelayedShipmentResponse> result = shipments.findOverdue(ShipmentStatus.TERMINAL, now).stream()
                .sorted(BY_PRIORITY_THEN_WEIGHT.thenComparing(Shipment::getExpectedDeliveryAt))
                .map(s -> DelayedShipmentResponse.from(s, now))
                .toList();
        return CompletableFuture.completedFuture(result);
    }

    @Async(AsyncConfig.REPORT_EXECUTOR)
    @Transactional(readOnly = true)
    public CompletableFuture<List<VehicleLoadResponse>> vehicleLoads() {
        // Most loaded first, so dispatchers see which vehicles are nearly full.
        return CompletableFuture.completedFuture(vehicles.findAll(Sort.by("registrationNumber")).stream()
                .map(VehicleLoadResponse::from)
                .sorted(Comparator.comparing(VehicleLoadResponse::utilizationPercent).reversed())
                .toList());
    }

    @Async(AsyncConfig.REPORT_EXECUTOR)
    @Transactional(readOnly = true)
    public CompletableFuture<List<CityDeliveryCount>> deliveriesByCity(Instant from, Instant to) {
        return CompletableFuture.completedFuture(shipments.countDeliveriesByCity(from, to));
    }

    @Async(AsyncConfig.REPORT_EXECUTOR)
    @Transactional(readOnly = true)
    public CompletableFuture<List<StatusCount>> createdByStatus(Instant from, Instant to) {
        return CompletableFuture.completedFuture(shipments.countCreatedByStatus(from, to));
    }
}
