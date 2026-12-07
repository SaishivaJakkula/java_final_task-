package com.example.shipment.service;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.report.CityDeliveryCount;
import com.example.shipment.dto.report.DailyReportResponse;
import com.example.shipment.dto.report.DelayedShipmentResponse;
import com.example.shipment.dto.report.StatusCount;
import com.example.shipment.dto.report.VehicleLoadResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Combines the individual reports. It lives in a separate bean from {@link ReportService}
 * so the calls go through Spring's proxy and really run in parallel.
 */
@Service
@RequiredArgsConstructor
public class DailyReportService {

    private final ReportService reports;
    private final AppProperties properties;
    private final Clock clock;

    public CompletableFuture<DailyReportResponse> dailyReport(LocalDate date) {
        LocalDate day = date != null ? date : today();
        Instant from = startOf(day);
        Instant to = startOf(day.plusDays(1));

        CompletableFuture<List<StatusCount>> statuses = reports.createdByStatus(from, to);
        CompletableFuture<List<CityDeliveryCount>> cities = reports.deliveriesByCity(from, to);
        CompletableFuture<List<DelayedShipmentResponse>> delayed = reports.delayedShipments();
        CompletableFuture<List<VehicleLoadResponse>> loads = reports.vehicleLoads();

        return CompletableFuture.allOf(statuses, cities, delayed, loads)
                .thenApply(ignored -> new DailyReportResponse(day, statuses.join(), cities.join(),
                        delayed.join(), loads.join()));
    }

    public CompletableFuture<List<CityDeliveryCount>> deliveriesByCity(LocalDate date) {
        LocalDate day = date != null ? date : today();
        return reports.deliveriesByCity(startOf(day), startOf(day.plusDays(1)));
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(zone()));
    }

    public Instant startOf(LocalDate day) {
        return day.atStartOfDay(zone()).toInstant();
    }

    private ZoneId zone() {
        return properties.shipment().zoneId();
    }
}
