package com.example.shipment.controller;

import com.example.shipment.dto.importing.ImportResult;
import com.example.shipment.service.CsvImportService;
import com.example.shipment.service.DailyReportService;
import com.example.shipment.service.ManifestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@Tag(name = "CSV import and manifest")
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
@RequiredArgsConstructor
public class ImportExportController {

    private static final MediaType TEXT_CSV = new MediaType("text", "csv");

    private final CsvImportService csvImportService;
    private final ManifestService manifestService;
    private final DailyReportService days;

    @Operation(summary = "Bulk-create shipments from a CSV file (columns: sender,receiver,weightKg,priority,sourceHubId,destinationHubId)")
    @PostMapping(value = "/imports/shipments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResult importShipments(@RequestPart("file") MultipartFile file, Authentication auth) {
        return csvImportService.importShipments(file, auth.getName());
    }

    @Operation(summary = "Download the loading manifest (CSV) for shipments assigned on a day (default today)")
    @GetMapping("/manifests/daily")
    public ResponseEntity<byte[]> dailyManifest(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate day = date != null ? date : days.today();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("manifest-" + day + ".csv").build().toString())
                .contentType(TEXT_CSV)
                .body(manifestService.dailyManifestCsv(day));
    }
}
