package com.example.shipment.service;

import com.example.shipment.TestData;
import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.shipment.AssignShipmentRequest;
import com.example.shipment.dto.shipment.CreateShipmentRequest;
import com.example.shipment.dto.shipment.ShipmentResponse;
import com.example.shipment.dto.shipment.StatusUpdateRequest;
import com.example.shipment.entity.Bike;
import com.example.shipment.entity.Driver;
import com.example.shipment.entity.Hub;
import com.example.shipment.entity.Priority;
import com.example.shipment.entity.RouteCriterion;
import com.example.shipment.entity.Role;
import com.example.shipment.entity.Shipment;
import com.example.shipment.entity.ShipmentStatus;
import com.example.shipment.entity.TrackingEvent;
import com.example.shipment.entity.Truck;
import com.example.shipment.entity.UserAccount;
import com.example.shipment.entity.Vehicle;
import com.example.shipment.exception.BadRequestException;
import com.example.shipment.exception.ConflictException;
import com.example.shipment.exception.DriverUnavailableException;
import com.example.shipment.exception.InvalidStatusTransitionException;
import com.example.shipment.exception.VehicleCapacityExceededException;
import com.example.shipment.repository.DriverRepository;
import com.example.shipment.repository.LoaderRepository;
import com.example.shipment.repository.ShipmentRepository;
import com.example.shipment.repository.TrackingEventRepository;
import com.example.shipment.repository.UserAccountRepository;
import com.example.shipment.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipmentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-07T06:00:00Z");
    private static final String DISPATCHER = "dispatcher@example.com";

    @Mock
    private ShipmentRepository shipments;
    @Mock
    private TrackingEventRepository events;
    @Mock
    private VehicleRepository vehicles;
    @Mock
    private DriverRepository drivers;
    @Mock
    private LoaderRepository loaders;
    @Mock
    private UserAccountRepository users;
    @Mock
    private RouteService routeService;
    @Mock
    private TrackingIdGenerator trackingIds;

    private ShipmentService service;

    private final Hub hyd = TestData.hub(1, "Hyderabad Hub", "Hyderabad");
    private final Hub wgl = TestData.hub(2, "Warangal Hub", "Warangal");
    private final Driver driver = TestData.driver(10, "Ravi Kumar");
    private final Truck truck = TestData.withId(new Truck("TS09TR1001"), 20);

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties(
                new AppProperties.Jwt("x".repeat(32), Duration.ofHours(2)),
                new AppProperties.Seed(false, false, null, null),
                new AppProperties.ShipmentRules(Duration.ofHours(24), 100, "Asia/Kolkata", 1000));
        service = new ShipmentService(shipments, events, vehicles, drivers, loaders, users, routeService, trackingIds,
                props, Clock.fixed(NOW, ZoneOffset.UTC));
        lenient().when(users.findByEmailIgnoreCase(DISPATCHER))
                .thenReturn(Optional.of(new UserAccount(DISPATCHER, "hash", Role.DISPATCHER, null)));
    }

    @Test
    void createPlansTheRouteAndExpectedDelivery() {
        when(routeService.planAndSave(1L, 2L, RouteCriterion.DISTANCE)).thenReturn(TestData.route(hyd, wgl, NOW));
        when(trackingIds.next()).thenReturn("SHP-20261207-AAAAAA");

        ShipmentResponse response = service.create(new CreateShipmentRequest(" Sai ", "Customer", new BigDecimal("12.5"),
                Priority.HIGH, 1L, 2L, null), DISPATCHER);

        assertThat(response.trackingId()).isEqualTo("SHP-20261207-AAAAAA");
        assertThat(response.sender()).isEqualTo("Sai");
        assertThat(response.status()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(response.routeId()).isEqualTo(7L);
        // 180 min route + 24 h handling buffer
        assertThat(response.expectedDeliveryAt()).isEqualTo(NOW.plus(Duration.ofMinutes(180)).plus(Duration.ofHours(24)));
        ArgumentCaptor<TrackingEvent> event = ArgumentCaptor.forClass(TrackingEvent.class);
        verify(events).save(event.capture());
        assertThat(event.getValue().getStatus()).isEqualTo(ShipmentStatus.CREATED);
        assertThat(event.getValue().getCreatedBy()).isEqualTo(DISPATCHER);
    }

    @Test
    void assignLoadsTheVehicleAndPacksTheShipment() {
        Shipment shipment = TestData.shipment("SHP-1", "500", hyd, wgl, NOW);
        stubLocks(shipment, truck);

        ShipmentResponse response = service.assign("SHP-1", new AssignShipmentRequest(20L, 10L, null), DISPATCHER);

        assertThat(response.status()).isEqualTo(ShipmentStatus.PACKED);
        assertThat(response.assignment().vehicleRegistration()).isEqualTo("TS09TR1001");
        assertThat(response.assignment().estimatedCost()).isEqualByComparingTo("3164.00"); // 500 + 18 x 148
        assertThat(truck.getCurrentLoadKg()).isEqualByComparingTo("500");
    }

    @Test
    void assignRejectsAShipmentThatIsAlreadyMoving() {
        Shipment shipment = TestData.shipment("SHP-1", "5", hyd, wgl, NOW);
        shipment.assign(truck, driver, null, BigDecimal.ONE, NOW);
        shipment.moveTo(ShipmentStatus.IN_TRANSIT, NOW);
        when(shipments.findByTrackingIdForUpdate("SHP-1")).thenReturn(Optional.of(shipment));

        assertThatThrownBy(() -> service.assign("SHP-1", new AssignShipmentRequest(20L, 10L, null), DISPATCHER))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Only CREATED");
        verify(vehicles, never()).findByIdForUpdate(anyLong());
    }

    @Test
    void assignRejectsParcelTooHeavyForTheVehicleType() {
        Shipment shipment = TestData.shipment("SHP-1", "25", hyd, wgl, NOW);
        Bike bike = TestData.withId(new Bike("TS09BK3001"), 21);
        stubLocks(shipment, bike);

        assertThatThrownBy(() -> service.assign("SHP-1", new AssignShipmentRequest(21L, 10L, null), DISPATCHER))
                .isInstanceOf(VehicleCapacityExceededException.class)
                .hasMessageContaining("BIKE takes parcels up to 10");
        assertThat(bike.getCurrentLoadKg()).isEqualByComparingTo("0");
    }

    @Test
    void assignRejectsDriverAlreadyOnAnotherActiveRoute() {
        Shipment shipment = TestData.shipment("SHP-1", "50", hyd, wgl, NOW);
        stubLocks(shipment, truck);
        when(shipments.driverHasOtherActiveRoute(eq(10L), any(), eq(20L), eq(1L), eq(2L))).thenReturn(true);

        assertThatThrownBy(() -> service.assign("SHP-1", new AssignShipmentRequest(20L, 10L, null), DISPATCHER))
                .isInstanceOf(DriverUnavailableException.class)
                .hasMessageContaining("another active route");
    }

    @Test
    void assignRejectsLoadAboveRemainingCapacity() {
        Shipment shipment = TestData.shipment("SHP-1", "600", hyd, wgl, NOW);
        truck.addLoad(new BigDecimal("9500"));
        stubLocks(shipment, truck);

        assertThatThrownBy(() -> service.assign("SHP-1", new AssignShipmentRequest(20L, 10L, null), DISPATCHER))
                .isInstanceOf(VehicleCapacityExceededException.class)
                .hasMessageContaining("only 500");
        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.CREATED);
    }

    @Test
    void deliveringFreesTheVehicleCapacity() {
        Shipment shipment = TestData.shipment("SHP-1", "500", hyd, wgl, NOW);
        truck.addLoad(new BigDecimal("500"));
        shipment.assign(truck, driver, null, BigDecimal.ONE, NOW);
        shipment.moveTo(ShipmentStatus.IN_TRANSIT, NOW);
        shipment.moveTo(ShipmentStatus.OUT_FOR_DELIVERY, NOW);
        when(shipments.findByTrackingIdForUpdate("SHP-1")).thenReturn(Optional.of(shipment));
        when(vehicles.findByIdForUpdate(20L)).thenReturn(Optional.of(truck));

        ShipmentResponse response = service.changeStatus("SHP-1",
                new StatusUpdateRequest(ShipmentStatus.DELIVERED, null, null), DISPATCHER);

        assertThat(response.status()).isEqualTo(ShipmentStatus.DELIVERED);
        assertThat(response.deliveredAt()).isEqualTo(NOW);
        assertThat(truck.getCurrentLoadKg()).isEqualByComparingTo("0");
    }

    @Test
    void rejectsSkippingStepsAndPackingViaStatusEndpoint() {
        Shipment shipment = TestData.shipment("SHP-1", "5", hyd, wgl, NOW);
        when(shipments.findByTrackingIdForUpdate("SHP-1")).thenReturn(Optional.of(shipment));

        assertThatThrownBy(() -> service.changeStatus("SHP-1",
                new StatusUpdateRequest(ShipmentStatus.DELIVERED, null, null), DISPATCHER))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("CREATED -> DELIVERED");
        assertThatThrownBy(() -> service.changeStatus("SHP-1",
                new StatusUpdateRequest(ShipmentStatus.PACKED, null, null), DISPATCHER))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void driverCannotUpdateSomeoneElsesShipment() {
        Shipment shipment = TestData.shipment("SHP-1", "5", hyd, wgl, NOW);
        shipment.assign(truck, driver, null, BigDecimal.ONE, NOW);
        when(shipments.findByTrackingIdForUpdate("SHP-1")).thenReturn(Optional.of(shipment));
        Driver other = TestData.driver(11, "Anil Reddy");
        when(users.findByEmailIgnoreCase("anil@example.com"))
                .thenReturn(Optional.of(new UserAccount("anil@example.com", "hash", Role.DRIVER, other)));

        assertThatThrownBy(() -> service.changeStatus("SHP-1",
                new StatusUpdateRequest(ShipmentStatus.IN_TRANSIT, null, null), "anil@example.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    private void stubLocks(Shipment shipment, Vehicle vehicle) {
        when(shipments.findByTrackingIdForUpdate(shipment.getTrackingId())).thenReturn(Optional.of(shipment));
        when(vehicles.findByIdForUpdate(vehicle.getId())).thenReturn(Optional.of(vehicle));
        when(drivers.findByIdForUpdate(10L)).thenReturn(Optional.of(driver));
    }
}
