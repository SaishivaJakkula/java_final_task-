package com.example.shipment.controller;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.shipment.AssignShipmentRequest;
import com.example.shipment.dto.shipment.CreateShipmentRequest;
import com.example.shipment.dto.shipment.ShipmentResponse;
import com.example.shipment.dto.shipment.StatusUpdateRequest;
import com.example.shipment.entity.ShipmentStatus;
import com.example.shipment.service.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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

@Tag(name = "Shipments")
@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class ShipmentController {

    private static final Set<String> SORTABLE =
            Set.of("createdAt", "expectedDeliveryAt", "weightKg", "trackingId", "status");

    private final ShipmentService shipmentService;
    private final AppProperties properties;

    @Operation(summary = "Create a shipment; the shortest route and expected delivery time are planned automatically")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentResponse create(@Valid @RequestBody CreateShipmentRequest request, Authentication auth) {
        return shipmentService.create(request, auth.getName());
    }

    @Operation(summary = "List shipments with paging, sorting and an optional status filter")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping
    public PageResponse<ShipmentResponse> list(@RequestParam(required = false) ShipmentStatus status,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(defaultValue = "createdAt") String sort,
                                               @RequestParam(defaultValue = "DESC") Sort.Direction direction) {
        return shipmentService.list(status, PageRequests.of(page, size, properties.shipment().maxPageSize(),
                sort, direction, SORTABLE));
    }

    @Operation(summary = "Shipments assigned to the logged-in driver")
    @PreAuthorize("hasRole('DRIVER')")
    @GetMapping("/assigned-to-me")
    public PageResponse<ShipmentResponse> mine(@RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               Authentication auth) {
        return shipmentService.listForDriver(auth.getName(), PageRequests.of(page, size,
                properties.shipment().maxPageSize(), "expectedDeliveryAt", Sort.Direction.ASC, SORTABLE));
    }

    @Operation(summary = "Get one shipment (drivers: only their own)")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','DRIVER')")
    @GetMapping("/{trackingId}")
    public ShipmentResponse get(@PathVariable String trackingId, Authentication auth) {
        return shipmentService.get(trackingId, auth.getName());
    }

    @Operation(summary = "Load a CREATED shipment onto a vehicle with a driver")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @PostMapping("/{trackingId}/assign")
    public ShipmentResponse assign(@PathVariable String trackingId,
                                   @Valid @RequestBody AssignShipmentRequest request, Authentication auth) {
        return shipmentService.assign(trackingId, request, auth.getName());
    }

    @Operation(summary = "Move a shipment to its next status (drivers: only their own)")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','DRIVER')")
    @PatchMapping("/{trackingId}/status")
    public ShipmentResponse changeStatus(@PathVariable String trackingId,
                                         @Valid @RequestBody StatusUpdateRequest request, Authentication auth) {
        return shipmentService.changeStatus(trackingId, request, auth.getName());
    }
}
