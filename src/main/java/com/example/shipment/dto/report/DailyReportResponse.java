package com.example.shipment.dto.report;

import java.time.LocalDate;
import java.util.List;

public record DailyReportResponse(LocalDate date,
                                  List<StatusCount> createdByStatus,
                                  List<CityDeliveryCount> deliveriesByCity,
                                  List<DelayedShipmentResponse> delayedShipments,
                                  List<VehicleLoadResponse> vehicleLoads) {
}
