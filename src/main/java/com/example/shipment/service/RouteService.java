package com.example.shipment.service;

import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.route.RouteEdgeRequest;
import com.example.shipment.dto.route.RouteEdgeResponse;
import com.example.shipment.dto.route.RouteResponse;
import com.example.shipment.dto.route.RouteSummaryResponse;
import com.example.shipment.entity.Hub;
import com.example.shipment.entity.Route;
import com.example.shipment.entity.RouteCriterion;
import com.example.shipment.entity.RouteEdge;
import com.example.shipment.exception.BadRequestException;
import com.example.shipment.exception.ConflictException;
import com.example.shipment.exception.ResourceNotFoundException;
import com.example.shipment.exception.RouteNotFoundException;
import com.example.shipment.repository.HubRepository;
import com.example.shipment.repository.RouteEdgeRepository;
import com.example.shipment.repository.RouteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RouteService {

    private final HubRepository hubs;
    private final RouteEdgeRepository edges;
    private final RouteRepository routes;
    private final Clock clock;

    @Transactional
    public RouteEdgeResponse addEdge(RouteEdgeRequest request) {
        if (request.fromHubId().equals(request.toHubId())) {
            throw new BadRequestException("A road must connect two different hubs");
        }
        Hub from = findHub(request.fromHubId(), "From hub");
        Hub to = findHub(request.toHubId(), "To hub");
        if (edges.existsByFromHub_IdAndToHub_Id(from.getId(), to.getId())) {
            throw new ConflictException("A road from " + from.getName() + " to " + to.getName() + " already exists");
        }
        RouteEdge edge = edges.save(new RouteEdge(from, to, request.distanceKm(), request.etaMinutes()));
        log.info("Added road {} -> {} ({} km, {} min)", from.getName(), to.getName(),
                request.distanceKm(), request.etaMinutes());
        return RouteEdgeResponse.from(edge);
    }

    @Transactional(readOnly = true)
    public PageResponse<RouteEdgeResponse> listEdges(Pageable pageable) {
        return PageResponse.from(edges.findAll(pageable).map(RouteEdgeResponse::from));
    }

    /**
     * Dijkstra's algorithm over the directed hub graph. The edge weight comes from the criterion
     * (distance or travel time). O(E log V) with a priority queue and lazy removal of stale entries.
     *
     * @throws RouteNotFoundException when the destination cannot be reached from the source
     */
    @Transactional(readOnly = true)
    public RoutePlan findBestRoute(Long sourceId, Long destinationId, RouteCriterion criterion) {
        if (sourceId.equals(destinationId)) {
            throw new BadRequestException("Source and destination hubs must be different");
        }
        Hub source = findHub(sourceId, "Source hub");
        Hub destination = findHub(destinationId, "Destination hub");

        Map<Long, List<RouteEdge>> outgoing = edges.findAllWithHubs().stream()
                .collect(Collectors.groupingBy(e -> e.getFromHub().getId()));

        Map<Long, Double> best = new HashMap<>();
        Map<Long, RouteEdge> arrivedVia = new HashMap<>();
        Set<Long> settled = new HashSet<>();
        PriorityQueue<QueueEntry> queue = new PriorityQueue<>(Comparator.comparingDouble(QueueEntry::cost));
        best.put(sourceId, 0.0);
        queue.add(new QueueEntry(sourceId, 0.0));

        while (!queue.isEmpty()) {
            QueueEntry current = queue.poll();
            if (!settled.add(current.hubId())) {
                continue; // stale entry: this hub was already reached more cheaply
            }
            if (current.hubId().equals(destinationId)) {
                break;
            }
            for (RouteEdge edge : outgoing.getOrDefault(current.hubId(), List.of())) {
                Long next = edge.getToHub().getId();
                double candidate = current.cost() + criterion.weight(edge);
                if (!settled.contains(next) && candidate < best.getOrDefault(next, Double.POSITIVE_INFINITY)) {
                    best.put(next, candidate);
                    arrivedVia.put(next, edge);
                    queue.add(new QueueEntry(next, candidate));
                }
            }
        }

        if (!arrivedVia.containsKey(destinationId)) {
            throw new RouteNotFoundException(source.getName(), destination.getName());
        }
        return buildPlan(criterion, sourceId, destination, arrivedVia);
    }

    /** Plans the best route and stores it with its stops. */
    @Transactional
    public Route planAndSave(Long sourceId, Long destinationId, RouteCriterion criterion) {
        RoutePlan plan = findBestRoute(sourceId, destinationId, criterion);
        Route route = routes.save(plan.toRoute(clock.instant()));
        log.info("Saved route {}: {} via {} stops, {} km, {} min", route.getId(), plan.hubs().stream()
                .map(Hub::getName).collect(Collectors.joining(" -> ")), plan.hubs().size(),
                plan.distanceKm(), plan.etaMinutes());
        return route;
    }

    @Transactional
    public RouteResponse planAndSaveResponse(Long sourceId, Long destinationId, RouteCriterion criterion) {
        return RouteResponse.from(planAndSave(sourceId, destinationId, criterion));
    }

    @Transactional(readOnly = true)
    public RouteResponse getRoute(Long id) {
        return RouteResponse.from(routes.findWithStops(id)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found: " + id)));
    }

    @Transactional(readOnly = true)
    public PageResponse<RouteSummaryResponse> listRoutes(Pageable pageable) {
        return PageResponse.from(routes.findAll(pageable).map(RouteSummaryResponse::from));
    }

    private RoutePlan buildPlan(RouteCriterion criterion, Long sourceId, Hub destination,
                                Map<Long, RouteEdge> arrivedVia) {
        List<RouteEdge> legs = new ArrayList<>();
        Long cursor = destination.getId();
        while (!cursor.equals(sourceId)) {
            RouteEdge edge = arrivedVia.get(cursor);
            legs.add(edge);
            cursor = edge.getFromHub().getId();
        }
        Collections.reverse(legs);

        List<Hub> path = new ArrayList<>();
        path.add(legs.get(0).getFromHub());
        legs.forEach(leg -> path.add(leg.getToHub()));
        BigDecimal distance = legs.stream().map(RouteEdge::getDistanceKm).reduce(BigDecimal.ZERO, BigDecimal::add);
        int eta = legs.stream().mapToInt(RouteEdge::getEtaMinutes).sum();
        return new RoutePlan(criterion, List.copyOf(path), List.copyOf(legs), distance, eta);
    }

    private Hub findHub(Long id, String label) {
        return hubs.findById(id).orElseThrow(() -> new ResourceNotFoundException(label + " not found: " + id));
    }

    private record QueueEntry(Long hubId, double cost) {
    }
}
