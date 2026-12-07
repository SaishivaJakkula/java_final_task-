package com.example.shipment.controller;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.route.RouteEdgeRequest;
import com.example.shipment.dto.route.RouteEdgeResponse;
import com.example.shipment.dto.route.RoutePlanRequest;
import com.example.shipment.dto.route.RouteResponse;
import com.example.shipment.dto.route.RouteSummaryResponse;
import com.example.shipment.entity.RouteCriterion;
import com.example.shipment.service.RouteService;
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

@Tag(name = "Routes")
@RestController
@RequestMapping("/api/routes")
@RequiredArgsConstructor
public class RouteController {

    private static final Set<String> EDGE_SORTABLE = Set.of("id", "distanceKm", "etaMinutes");
    private static final Set<String> ROUTE_SORTABLE = Set.of("createdAt", "totalDistanceKm", "totalEtaMinutes");

    private final RouteService routeService;
    private final AppProperties properties;

    @Operation(summary = "Add a one-way road between two hubs (admin)")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/edges")
    @ResponseStatus(HttpStatus.CREATED)
    public RouteEdgeResponse addEdge(@Valid @RequestBody RouteEdgeRequest request) {
        return routeService.addEdge(request);
    }

    @Operation(summary = "List roads between hubs (paged)")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping("/edges")
    public PageResponse<RouteEdgeResponse> listEdges(@RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size,
                                                     @RequestParam(defaultValue = "id") String sort,
                                                     @RequestParam(defaultValue = "ASC") Sort.Direction direction) {
        return routeService.listEdges(PageRequests.of(page, size, properties.shipment().maxPageSize(),
                sort, direction, EDGE_SORTABLE));
    }

    @Operation(summary = "Preview the best route between two hubs without saving it. "
            + "optimizeBy=DISTANCE (shortest, also cheapest) or TIME (fastest)")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping("/plan")
    public RouteResponse plan(@RequestParam Long sourceHubId, @RequestParam Long destinationHubId,
                              @RequestParam(defaultValue = "DISTANCE") RouteCriterion optimizeBy) {
        return routeService.findBestRoute(sourceHubId, destinationHubId, optimizeBy).toResponse();
    }

    @Operation(summary = "Plan the best route and save it with its ordered stops")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RouteResponse planAndSave(@Valid @RequestBody RoutePlanRequest request) {
        RouteCriterion criterion = request.optimizeBy() == null ? RouteCriterion.DISTANCE : request.optimizeBy();
        return routeService.planAndSaveResponse(request.sourceHubId(), request.destinationHubId(), criterion);
    }

    @Operation(summary = "List saved routes (paged)")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER')")
    @GetMapping
    public PageResponse<RouteSummaryResponse> list(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @RequestParam(defaultValue = "createdAt") String sort,
                                                   @RequestParam(defaultValue = "DESC") Sort.Direction direction) {
        return routeService.listRoutes(PageRequests.of(page, size, properties.shipment().maxPageSize(),
                sort, direction, ROUTE_SORTABLE));
    }

    @Operation(summary = "A saved route with all its stops, distances and ETAs")
    @PreAuthorize("hasAnyRole('ADMIN','DISPATCHER','DRIVER')")
    @GetMapping("/{id}")
    public RouteResponse get(@PathVariable Long id) {
        return routeService.getRoute(id);
    }
}
