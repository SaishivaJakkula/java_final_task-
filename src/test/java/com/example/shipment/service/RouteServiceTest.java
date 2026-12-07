package com.example.shipment.service;

import com.example.shipment.entity.Hub;
import com.example.shipment.entity.RouteCriterion;
import com.example.shipment.exception.BadRequestException;
import com.example.shipment.exception.ResourceNotFoundException;
import com.example.shipment.repository.HubRepository;
import com.example.shipment.repository.RouteEdgeRepository;
import com.example.shipment.repository.RouteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.example.shipment.TestData.edge;
import static com.example.shipment.TestData.hub;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouteServiceTest {

    @Mock
    private HubRepository hubs;
    @Mock
    private RouteEdgeRepository edges;
    @Mock
    private RouteRepository routes;
    @InjectMocks
    private RouteService routeService;

    private final Hub hyd = hub(1, "Hyderabad", "Hyderabad");
    private final Hub wgl = hub(2, "Warangal", "Warangal");
    private final Hub knr = hub(3, "Karimnagar", "Karimnagar");
    private final Hub kmm = hub(4, "Khammam", "Khammam");

    @BeforeEach
    void hubsExist() {
        for (Hub h : List.of(hyd, wgl, knr, kmm)) {
            lenient().when(hubs.findById(h.getId())).thenReturn(Optional.of(h));
        }
    }

    @Test
    void picksTheShortestMultiHopRouteOverADirectLongerOne() {
        when(edges.findAllWithHubs()).thenReturn(List.of(
                edge(hyd, kmm, "300", 400),   // direct but long
                edge(hyd, wgl, "148", 180),
                edge(wgl, kmm, "120", 150),
                edge(hyd, knr, "165", 210)));

        RoutePlan plan = routeService.findBestRoute(1L, 4L, RouteCriterion.DISTANCE);

        assertThat(plan.hubs()).extracting(Hub::getName).containsExactly("Hyderabad", "Warangal", "Khammam");
        assertThat(plan.distanceKm()).isEqualByComparingTo("268");
        assertThat(plan.etaMinutes()).isEqualTo(330);
        assertThat(plan.legs()).hasSize(2);
    }

    @Test
    void fastestRouteCanDifferFromShortest() {
        when(edges.findAllWithHubs()).thenReturn(List.of(
                edge(hyd, kmm, "300", 240),   // longer but on a highway: faster
                edge(hyd, wgl, "148", 180),
                edge(wgl, kmm, "120", 150)));

        assertThat(routeService.findBestRoute(1L, 4L, RouteCriterion.DISTANCE).hubs()).hasSize(3);
        RoutePlan fastest = routeService.findBestRoute(1L, 4L, RouteCriterion.TIME);
        assertThat(fastest.hubs()).extracting(Hub::getName).containsExactly("Hyderabad", "Khammam");
        assertThat(fastest.etaMinutes()).isEqualTo(240);
    }

    @Test
    void planConvertsToOrderedStops() {
        when(edges.findAllWithHubs()).thenReturn(List.of(edge(hyd, wgl, "148", 180), edge(wgl, kmm, "120", 150)));

        var route = routeService.findBestRoute(1L, 4L, RouteCriterion.DISTANCE).toRoute(java.time.Instant.now());

        assertThat(route.getStops()).extracting(s -> s.getHub().getName())
                .containsExactly("Hyderabad", "Warangal", "Khammam");
        assertThat(route.getStops()).extracting(s -> s.getSequence()).containsExactly(1, 2, 3);
        assertThat(route.getStops().get(2).getDistanceFromPreviousKm()).isEqualByComparingTo("120");
    }

    @Test
    void edgesAreOneWay() {
        when(edges.findAllWithHubs()).thenReturn(List.of(edge(hyd, wgl, "148", 180)));

        assertThat(routeService.findBestRoute(1L, 2L, RouteCriterion.DISTANCE).hubs()).hasSize(2);
        assertThatThrownBy(() -> routeService.findBestRoute(2L, 1L, RouteCriterion.DISTANCE))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("No route");
    }

    @Test
    void rejectsSameHubAndUnknownHub() {
        assertThatThrownBy(() -> routeService.findBestRoute(1L, 1L, RouteCriterion.DISTANCE)).isInstanceOf(BadRequestException.class);
        when(hubs.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> routeService.findBestRoute(1L, 99L, RouteCriterion.DISTANCE))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Destination hub");
    }
}
