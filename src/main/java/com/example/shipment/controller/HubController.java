package com.example.shipment.controller;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.hub.HubRequest;
import com.example.shipment.dto.hub.HubResponse;
import com.example.shipment.service.HubService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@Tag(name = "Hubs")
@RestController
@RequestMapping("/api/hubs")
@RequiredArgsConstructor
public class HubController {

    private static final Set<String> SORTABLE = Set.of("name", "city", "capacityKg", "type", "createdAt");

    private final HubService hubService;
    private final AppProperties properties;

    @Operation(summary = "Create a warehouse or hub (admin)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HubResponse create(@Valid @RequestBody HubRequest request) {
        return hubService.create(request);
    }

    @Operation(summary = "List hubs (paged, sortable by name, city, capacityKg, type, createdAt)")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping
    public PageResponse<HubResponse> list(@RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size,
                                     @RequestParam(defaultValue = "name") String sort,
                                     @RequestParam(defaultValue = "ASC") Sort.Direction direction) {
        return hubService.list(PageRequests.of(page, size, properties.shipment().maxPageSize(), sort, direction, SORTABLE));
    }

    @Operation(summary = "Get one hub")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping("/{id}")
    public HubResponse get(@PathVariable Long id) {
        return hubService.get(id);
    }
}
