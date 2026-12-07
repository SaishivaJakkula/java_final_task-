package com.example.shipment.service;

import com.example.shipment.entity.Shipment;
import com.example.shipment.repository.ShipmentRepository;
import com.example.shipment.util.CsvWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Daily loading manifest: every shipment assigned on the given day, grouped by vehicle, highest priority and heaviest first. */
@Service
@RequiredArgsConstructor
public class ManifestService {

    private static final List<String> HEADER = List.of("vehicle", "vehicleType", "driver", "loader", "trackingId", "sender",
            "receiver", "fromHub", "toHub", "weightKg", "priority", "status", "expectedDeliveryAt");

    private final ShipmentRepository shipments;
    private final DailyReportService days;

    @Transactional(readOnly = true)
    public byte[] dailyManifestCsv(LocalDate date) {
        List<Shipment> assigned = shipments.findAssignedBetween(days.startOf(date), days.startOf(date.plusDays(1)))
                .stream()
                .sorted(Comparator.comparing((Shipment s) -> s.getVehicle().getRegistrationNumber())
                        .thenComparing(ReportService.BY_PRIORITY_THEN_WEIGHT))
                .toList();
        StringBuilder csv = new StringBuilder("﻿"); // BOM so Excel opens UTF-8 correctly
        csv.append(CsvWriter.line(HEADER));
        for (Shipment s : assigned) {
            csv.append(CsvWriter.line(Arrays.asList(
                    s.getVehicle().getRegistrationNumber(), s.getVehicle().getType(), s.getDriver().getName(),
                    s.getLoader() == null ? "" : s.getLoader().getName(),
                    s.getTrackingId(), s.getSender(), s.getReceiver(), s.getSourceHub().getName(),
                    s.getDestinationHub().getName(), s.getWeightKg(), s.getPriority(), s.getStatus(),
                    s.getExpectedDeliveryAt())));
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }
}
