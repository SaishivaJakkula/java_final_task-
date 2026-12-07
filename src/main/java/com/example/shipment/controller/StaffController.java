package com.example.shipment.controller;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.staff.StaffRequest;
import com.example.shipment.dto.staff.StaffResponse;
import com.example.shipment.entity.StaffType;
import com.example.shipment.service.StaffService;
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

@Tag(name = "Staff")
@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
public class StaffController {

    private static final Set<String> SORTABLE = Set.of("name", "email", "createdAt");

    private final StaffService staffService;
    private final AppProperties properties;

    @Operation(summary = "Create a driver, dispatcher (both with a login) or loader (admin)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@Valid @RequestBody StaffRequest request) {
        return staffService.create(request);
    }

    @Operation(summary = "List staff (paged), optionally only DRIVER, DISPATCHER or LOADER")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping
    public PageResponse<StaffResponse> list(@RequestParam(required = false) StaffType type,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size,
                                     @RequestParam(defaultValue = "name") String sort,
                                     @RequestParam(defaultValue = "ASC") Sort.Direction direction) {
        return staffService.list(type, PageRequests.of(page, size, properties.shipment().maxPageSize(), sort, direction, SORTABLE));
    }

    @Operation(summary = "Get one staff member")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping("/{id}")
    public StaffResponse get(@PathVariable Long id) {
        return staffService.get(id);
    }

    @Operation(summary = "Deactivate a staff member and disable any login (admin)")
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/deactivate")
    public StaffResponse deactivate(@PathVariable Long id) {
        return staffService.deactivate(id);
    }
}
