package com.example.shipment.service;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.common.PageResponse;
import com.example.shipment.dto.shipment.AssignShipmentRequest;
import com.example.shipment.dto.shipment.CreateShipmentRequest;
import com.example.shipment.dto.shipment.PublicTrackingResponse;
import com.example.shipment.dto.shipment.ShipmentResponse;
import com.example.shipment.dto.shipment.StatusUpdateRequest;
import com.example.shipment.dto.shipment.TrackingEventResponse;
import com.example.shipment.entity.Driver;
import com.example.shipment.entity.Loader;
import com.example.shipment.entity.Route;
import com.example.shipment.entity.Role;
import com.example.shipment.entity.Shipment;
import com.example.shipment.entity.ShipmentStatus;
import com.example.shipment.entity.TrackingEvent;
import com.example.shipment.entity.UserAccount;
import com.example.shipment.entity.Vehicle;
import com.example.shipment.exception.BadRequestException;
import com.example.shipment.exception.BusinessRuleException;
import com.example.shipment.exception.ConflictException;
import com.example.shipment.exception.DriverUnavailableException;
import com.example.shipment.exception.InvalidStatusTransitionException;
import com.example.shipment.exception.ResourceNotFoundException;
import com.example.shipment.exception.VehicleCapacityExceededException;
import com.example.shipment.repository.DriverRepository;
import com.example.shipment.repository.LoaderRepository;
import com.example.shipment.repository.ShipmentRepository;
import com.example.shipment.repository.TrackingEventRepository;
import com.example.shipment.repository.UserAccountRepository;
import com.example.shipment.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Shipment lifecycle: create, assign, change status, track.
 * <p>
 * Locking: every write locks rows in the same order (shipment, then vehicle, then driver),
 * so two concurrent requests can wait for each other but can never deadlock.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentService {

    private static final int MAX_ID_ATTEMPTS = 5;

    private final ShipmentRepository shipments;
    private final TrackingEventRepository events;
    private final VehicleRepository vehicles;
    private final DriverRepository drivers;
    private final LoaderRepository loaders;
    private final UserAccountRepository users;
    private final RouteService routeService;
    private final TrackingIdGenerator trackingIds;
    private final AppProperties properties;
    private final Clock clock;

    @Transactional
    public ShipmentResponse create(CreateShipmentRequest request, String actorEmail) {
        // Plans and saves the route. Also checks both hubs exist and are connected; with no route, nothing is saved.
        Route route = routeService.planAndSave(request.sourceHubId(), request.destinationHubId(), request.criterion());
        Instant now = clock.instant();
        Instant expectedDelivery = now.plus(Duration.ofMinutes(route.getTotalEtaMinutes()))
                .plus(properties.shipment().handlingBuffer());

        Shipment shipment = new Shipment(newTrackingId(), request.sender().trim(), request.receiver().trim(),
                request.weightKg(), request.priority(), route, expectedDelivery, now);
        shipments.save(shipment);
        events.save(new TrackingEvent(shipment, ShipmentStatus.CREATED, route.getSourceHub().getName(),
                "Shipment registered", actorEmail, now));
        log.info("Shipment {} created by {}: {} -> {}, {} kg", shipment.getTrackingId(), actorEmail,
                route.getSourceHub().getName(), route.getDestinationHub().getName(), shipment.getWeightKg());
        return ShipmentResponse.from(shipment);
    }

    @Transactional
    public ShipmentResponse assign(String trackingId, AssignShipmentRequest request, String actorEmail) {
        Shipment shipment = lockShipment(trackingId);
        if (shipment.getStatus() != ShipmentStatus.CREATED) {
            throw new ConflictException("Only CREATED shipments can be assigned; " + trackingId
                    + " is " + shipment.getStatus());
        }
        Vehicle vehicle = vehicles.findByIdForUpdate(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + request.vehicleId()));
        Driver driver = drivers.findByIdForUpdate(request.driverId())
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found: " + request.driverId()));
        Loader loader = request.loaderId() == null ? null : loaders.findById(request.loaderId())
                .orElseThrow(() -> new ResourceNotFoundException("Loader not found: " + request.loaderId()));

        checkCanAssign(shipment, vehicle, driver, loader);

        // Vehicle load, shipment status and tracking event change in one transaction: all or nothing.
        vehicle.addLoad(shipment.getWeightKg());
        Instant now = clock.instant();
        shipment.assign(vehicle, driver, loader, vehicle.estimateTripCost(shipment.getPlannedDistanceKm()), now);
        events.save(new TrackingEvent(shipment, ShipmentStatus.PACKED, shipment.getSourceHub().getName(),
                "Packed and loaded on " + vehicle.getType() + " " + vehicle.getRegistrationNumber()
                        + ", driver " + driver.getName()
                        + (loader == null ? "" : ", loaded by " + loader.getName()), actorEmail, now));
        log.info("Shipment {} assigned to vehicle {} and driver {} by {}", trackingId,
                vehicle.getRegistrationNumber(), driver.getId(), actorEmail);
        return ShipmentResponse.from(shipment);
    }

    @Transactional
    public ShipmentResponse changeStatus(String trackingId, StatusUpdateRequest request, String actorEmail) {
        Shipment shipment = lockShipment(trackingId);
        UserAccount actor = findActor(actorEmail);
        if (actor.getRole() == Role.DRIVER && !shipment.isAssignedTo(actor.getStaffId())) {
            throw new AccessDeniedException("Drivers can only update their own shipments");
        }
        ShipmentStatus next = request.status();
        if (next == ShipmentStatus.PACKED) {
            throw new BadRequestException("Use POST /api/shipments/" + trackingId + "/assign to pack a shipment");
        }
        if (!shipment.getStatus().canMoveTo(next)) {
            throw new InvalidStatusTransitionException(shipment.getStatus(), next);
        }

        Instant now = clock.instant();
        shipment.moveTo(next, now);
        if (next.isTerminal()) {
            // Delivered or failed: the parcel is off the vehicle, so its capacity is free again.
            Vehicle vehicle = vehicles.findByIdForUpdate(shipment.getVehicle().getId())
                    .orElseThrow(() -> new IllegalStateException("Assigned vehicle disappeared"));
            vehicle.releaseLoad(shipment.getWeightKg());
        }
        String location = StringUtils.hasText(request.location()) ? request.location().trim() : defaultLocation(shipment, next);
        String description = StringUtils.hasText(request.description()) ? request.description().trim() : defaultDescription(next);
        events.save(new TrackingEvent(shipment, next, location, description, actorEmail, now));
        log.info("Shipment {} moved to {} by {}", trackingId, next, actorEmail);
        return ShipmentResponse.from(shipment);
    }

    @Transactional(readOnly = true)
    public ShipmentResponse get(String trackingId, String actorEmail) {
        Shipment shipment = findShipment(trackingId);
        UserAccount actor = findActor(actorEmail);
        if (actor.getRole() == Role.DRIVER && !shipment.isAssignedTo(actor.getStaffId())) {
            throw new AccessDeniedException("Drivers can only view their own shipments");
        }
        return ShipmentResponse.from(shipment);
    }

    @Transactional(readOnly = true)
    public PageResponse<ShipmentResponse> list(ShipmentStatus status, Pageable pageable) {
        Page<Shipment> page = status == null ? shipments.findAll(pageable) : shipments.findByStatus(status, pageable);
        return PageResponse.from(page.map(ShipmentResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<ShipmentResponse> listForDriver(String driverEmail, Pageable pageable) {
        UserAccount actor = findActor(driverEmail);
        if (actor.getStaffId() == null) {
            throw new BadRequestException("This account is not linked to a driver");
        }
        return PageResponse.from(shipments.findByDriver_Id(actor.getStaffId(), pageable).map(ShipmentResponse::from));
    }

    /** Public view for customers: only status, cities and history. */
    @Transactional(readOnly = true)
    public PublicTrackingResponse track(String trackingId) {
        Shipment shipment = findShipment(trackingId);
        List<TrackingEventResponse> history = events.findByShipment_IdOrderByEventTimeAscIdAsc(shipment.getId())
                .stream().map(TrackingEventResponse::from).toList();
        return new PublicTrackingResponse(shipment.getTrackingId(), shipment.getStatus(),
                shipment.getSourceHub().getCity(), shipment.getDestinationHub().getCity(),
                shipment.getExpectedDeliveryAt(), shipment.getDeliveredAt(), history);
    }

    private void checkCanAssign(Shipment shipment, Vehicle vehicle, Driver driver, Loader loader) {
        if (loader != null && !loader.isActive()) {
            throw new BusinessRuleException("Loader " + loader.getName() + " is inactive");
        }
        if (!driver.isActive()) {
            throw new BusinessRuleException("Driver " + driver.getName() + " is inactive");
        }
        if (!vehicle.isActive()) {
            throw new BusinessRuleException("Vehicle " + vehicle.getRegistrationNumber() + " is out of service");
        }
        if (shipment.getWeightKg().compareTo(vehicle.getMaxParcelWeightKg()) > 0) {
            throw new VehicleCapacityExceededException(vehicle.getType().name(), vehicle.getMaxParcelWeightKg(),
                    shipment.getWeightKg(), true);
        }
        if (!vehicle.canCarry(shipment.getWeightKg())) {
            throw new VehicleCapacityExceededException(vehicle.getRegistrationNumber(),
                    vehicle.getAvailableCapacityKg(), shipment.getWeightKg());
        }
        if (shipments.driverHasOtherActiveRoute(driver.getId(), ShipmentStatus.ACTIVE, vehicle.getId(),
                shipment.getSourceHub().getId(), shipment.getDestinationHub().getId())) {
            throw new DriverUnavailableException(driver.getName());
        }
        if (shipments.existsByVehicle_IdAndStatusInAndDriver_IdNot(vehicle.getId(), ShipmentStatus.ACTIVE, driver.getId())) {
            throw new ConflictException("Vehicle " + vehicle.getRegistrationNumber() + " is already assigned to another driver");
        }
    }

    private String newTrackingId() {
        for (int attempt = 0; attempt < MAX_ID_ATTEMPTS; attempt++) {
            String candidate = trackingIds.next();
            if (!shipments.existsByTrackingId(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique tracking ID");
    }

    private Shipment lockShipment(String trackingId) {
        return shipments.findByTrackingIdForUpdate(trackingId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found: " + trackingId));
    }

    private Shipment findShipment(String trackingId) {
        return shipments.findByTrackingId(trackingId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment not found: " + trackingId));
    }

    private UserAccount findActor(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AccessDeniedException("Unknown user"));
    }

    private static String defaultLocation(Shipment shipment, ShipmentStatus status) {
        return switch (status) {
            case IN_TRANSIT -> "Departed " + shipment.getSourceHub().getName();
            case OUT_FOR_DELIVERY, DELIVERED, FAILED -> shipment.getDestinationHub().getCity();
            default -> null;
        };
    }

    private static String defaultDescription(ShipmentStatus status) {
        return switch (status) {
            case IN_TRANSIT -> "Shipment is on the way";
            case OUT_FOR_DELIVERY -> "Out for delivery";
            case DELIVERED -> "Delivered to receiver";
            case FAILED -> "Delivery failed";
            default -> null;
        };
    }
}
