package com.example.shipment.service;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.importing.ImportResult;
import com.example.shipment.dto.shipment.CreateShipmentRequest;
import com.example.shipment.dto.shipment.ShipmentResponse;
import com.example.shipment.entity.Priority;
import com.example.shipment.exception.ApiException;
import com.example.shipment.exception.BadRequestException;
import com.example.shipment.util.CsvParser;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Bulk-creates shipments from CSV. Each row is saved in its own transaction, so one bad row
 * does not stop the others; every rejected row is reported with its row number and reason.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CsvImportService {

    public static final List<String> COLUMNS =
            List.of("sender", "receiver", "weightKg", "priority", "sourceHubId", "destinationHubId");

    private final ShipmentService shipmentService;
    private final Validator validator;
    private final AppProperties properties;

    public ImportResult importShipments(MultipartFile file, String actorEmail) {
        List<List<String>> rows = readRows(file);
        if (rows.isEmpty()) {
            throw new BadRequestException("CSV file has no rows");
        }
        checkHeader(rows.get(0));
        List<List<String>> data = rows.subList(1, rows.size());
        int maxRows = properties.shipment().maxImportRows();
        if (data.size() > maxRows) {
            throw new BadRequestException("CSV has " + data.size() + " data rows; the limit is " + maxRows);
        }

        List<String> created = new ArrayList<>();
        List<ImportResult.RowError> errors = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) {
            int rowNumber = i + 2; // 1-based, after the header row
            try {
                CreateShipmentRequest request = toRequest(data.get(i));
                ShipmentResponse shipment = shipmentService.create(request, actorEmail);
                created.add(shipment.trackingId());
            } catch (RowException | ApiException ex) {
                errors.add(new ImportResult.RowError(rowNumber, ex.getMessage()));
            } catch (DataAccessException ex) {
                log.warn("Database error importing row {}", rowNumber, ex);
                errors.add(new ImportResult.RowError(rowNumber, "Could not be saved"));
            }
        }
        log.info("CSV import by {}: {} imported, {} rejected", actorEmail, created.size(), errors.size());
        return new ImportResult(data.size(), created.size(), errors.size(), created, errors);
    }

    private List<List<String>> readRows(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Upload a non-empty CSV file in the 'file' field");
        }
        String name = file.getOriginalFilename();
        if (name != null && !name.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new BadRequestException("Only .csv files are accepted");
        }
        try (Reader reader = new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8)) {
            return CsvParser.parse(reader);
        } catch (IOException ex) {
            throw new BadRequestException("Could not read CSV: " + ex.getMessage());
        }
    }

    private void checkHeader(List<String> header) {
        List<String> actual = header.stream()
                .map(h -> h.replace("﻿", "").trim())
                .toList();
        boolean matches = actual.size() == COLUMNS.size()
                && IntStream.range(0, COLUMNS.size())
                .allMatch(i -> COLUMNS.get(i).equalsIgnoreCase(actual.get(i)));
        if (!matches) {
            throw new BadRequestException("First row must be the header: " + String.join(",", COLUMNS));
        }
    }

    private CreateShipmentRequest toRequest(List<String> cells) {
        if (cells.size() != COLUMNS.size()) {
            throw new RowException("Expected " + COLUMNS.size() + " columns but found " + cells.size());
        }
        CreateShipmentRequest request = new CreateShipmentRequest(
                cells.get(0).trim(),
                cells.get(1).trim(),
                parseDecimal(cells.get(2), "weightKg"),
                parsePriority(cells.get(3)),
                parseId(cells.get(4), "sourceHubId"),
                parseId(cells.get(5), "destinationHubId"),
                null);
        Set<ConstraintViolation<CreateShipmentRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new RowException(violations.stream()
                    .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .collect(Collectors.joining("; ")));
        }
        return request;
    }

    private static BigDecimal parseDecimal(String value, String column) {
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException ex) {
            throw new RowException(column + " '" + value + "' is not a number");
        }
    }

    private static Long parseId(String value, String column) {
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException ex) {
            throw new RowException(column + " '" + value + "' is not a whole number");
        }
    }

    private static Priority parsePriority(String value) {
        try {
            return Priority.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new RowException("priority '" + value + "' must be one of " + Arrays.toString(Priority.values()));
        }
    }

    /** A problem with one row's content. */
    private static final class RowException extends RuntimeException {
        RowException(String message) {
            super(message);
        }
    }
}
