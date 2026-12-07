package com.example.shipment.controller;

import com.example.shipment.dto.shipment.PublicTrackingResponse;
import com.example.shipment.service.ShipmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Public tracking")
@RestController
@RequestMapping("/api/tracking")
@RequiredArgsConstructor
public class TrackingController {

    private final ShipmentService shipmentService;

    @Operation(summary = "Public: status and history for a tracking ID (no login needed)")
    @SecurityRequirements
    @GetMapping("/{trackingId}")
    public PublicTrackingResponse track(@PathVariable String trackingId) {
        return shipmentService.track(trackingId);
    }
}
