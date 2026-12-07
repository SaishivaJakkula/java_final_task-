package com.example.shipment.dto.importing;

import java.util.List;

public record ImportResult(int totalRows, int imported, int failed, List<String> createdTrackingIds,
                           List<RowError> errors) {

    public record RowError(int row, String message) {
    }
}
