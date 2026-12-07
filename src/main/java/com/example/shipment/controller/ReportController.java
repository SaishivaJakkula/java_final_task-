package com.example.shipment.controller;

import com.example.shipment.dto.report.CityDeliveryCount;
import com.example.shipment.dto.report.DailyReportResponse;
import com.example.shipment.dto.report.DelayedShipmentResponse;
import com.example.shipment.dto.report.VehicleLoadResponse;
import com.example.shipment.service.DailyReportService;
import com.example.shipment.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Tag(name = "Reports")
@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;
    private final DailyReportService dailyReportService;

    @Operation(summary = "Daily summary; the four parts are computed in parallel. Date defaults to today.")
    @GetMapping("/daily")
    public CompletableFuture<DailyReportResponse> daily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return dailyReportService.dailyReport(date);
    }

    @Operation(summary = "Shipments past their expected delivery time, most urgent first")
    @GetMapping("/delayed")
    public CompletableFuture<List<DelayedShipmentResponse>> delayed() {
        return reportService.delayedShipments();
    }

    @Operation(summary = "Current load and utilisation of every vehicle")
    @GetMapping("/vehicle-loads")
    public CompletableFuture<List<VehicleLoadResponse>> vehicleLoads() {
        return reportService.vehicleLoads();
    }

    @Operation(summary = "Deliveries per destination city on a day (default today)")
    @GetMapping("/deliveries-by-city")
    public CompletableFuture<List<CityDeliveryCount>> deliveriesByCity(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return dailyReportService.deliveriesByCity(date);
    }
}
