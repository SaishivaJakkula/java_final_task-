package com.example.shipment;

import com.example.shipment.entity.Driver;
import com.example.shipment.entity.Hub;
import com.example.shipment.entity.HubType;
import com.example.shipment.entity.Priority;
import com.example.shipment.entity.Route;
import com.example.shipment.entity.RouteCriterion;
import com.example.shipment.entity.RouteEdge;
import com.example.shipment.entity.Shipment;
import com.example.shipment.entity.Vehicle;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;

/** Builders for entities with IDs set, for unit tests that do not touch a database. */
public final class TestData {

    private TestData() {
    }

    public static Hub hub(long id, String name, String city) {
        Hub hub = new Hub(name, HubType.HUB, city, new BigDecimal("10000"));
        ReflectionTestUtils.setField(hub, "id", id);
        return hub;
    }

    public static RouteEdge edge(Hub from, Hub to, String km, int eta) {
        return new RouteEdge(from, to, new BigDecimal(km), eta);
    }

    public static <V extends Vehicle> V withId(V vehicle, long id) {
        ReflectionTestUtils.setField(vehicle, "id", id);
        return vehicle;
    }

    public static Driver driver(long id, String name) {
        Driver driver = new Driver(name, name.toLowerCase().replace(' ', '.') + "@example.com", "9876543210", "LIC" + id);
        ReflectionTestUtils.setField(driver, "id", id);
        return driver;
    }

    /** A direct two-stop route of 148 km / 180 min. */
    public static Route route(Hub from, Hub to, Instant createdAt) {
        Route route = new Route(from, to, RouteCriterion.DISTANCE, new BigDecimal("148"), 180, createdAt);
        route.addStop(from, BigDecimal.ZERO, 0);
        route.addStop(to, new BigDecimal("148"), 180);
        ReflectionTestUtils.setField(route, "id", 7L);
        return route;
    }

    public static Shipment shipment(String trackingId, String weightKg, Hub from, Hub to, Instant createdAt) {
        Shipment shipment = new Shipment(trackingId, "Sender", "Receiver", new BigDecimal(weightKg), Priority.NORMAL,
                route(from, to, createdAt), createdAt.plusSeconds(3600 * 27), createdAt);
        ReflectionTestUtils.setField(shipment, "id", 1L);
        return shipment;
    }
}
