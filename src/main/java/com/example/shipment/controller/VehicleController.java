package com.example.shipment.controller;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.vehicle.VehicleRequest;
import com.example.shipment.dto.vehicle.VehicleResponse;
import com.example.shipment.service.VehicleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@Tag(name = "Vehicles")
@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class VehicleController {

    private static final Set<String> SORTABLE = Set.of("registrationNumber", "capacityKg", "currentLoadKg", "costPerKm");

    private final VehicleService vehicleService;
    private final AppProperties properties;

    @Operation(summary = "Register a truck, van or bike (admin)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse create(@Valid @RequestBody VehicleRequest request) {
        return vehicleService.create(request);
    }

    @Operation(summary = "List vehicles with current load (paged, sortable)")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping
    public PageResponse<VehicleResponse> list(@RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size,
                                     @RequestParam(defaultValue = "registrationNumber") String sort,
                                     @RequestParam(defaultValue = "ASC") Sort.Direction direction) {
        return vehicleService.list(PageRequests.of(page, size, properties.shipment().maxPageSize(), sort, direction, SORTABLE));
    }

    @Operation(summary = "Get one vehicle")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping("/{id}")
    public VehicleResponse get(@PathVariable Long id) {
        return vehicleService.get(id);
    }

    @Operation(summary = "Put a vehicle in or out of service (admin)")
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/active")
    public VehicleResponse setActive(@PathVariable Long id, @RequestParam boolean active) {
        return vehicleService.setActive(id, active);
    }
}
