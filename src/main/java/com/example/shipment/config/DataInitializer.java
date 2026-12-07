package com.example.shipment.config;

import com.example.shipment.entity.Bike;
import com.example.shipment.entity.Dispatcher;
import com.example.shipment.entity.Driver;
import com.example.shipment.entity.Hub;
import com.example.shipment.entity.HubType;
import com.example.shipment.entity.Loader;
import com.example.shipment.entity.Role;
import com.example.shipment.entity.RouteEdge;
import com.example.shipment.entity.Truck;
import com.example.shipment.entity.UserAccount;
import com.example.shipment.entity.Van;
import com.example.shipment.repository.HubRepository;
import com.example.shipment.repository.RouteEdgeRepository;
import com.example.shipment.repository.StaffRepository;
import com.example.shipment.repository.UserAccountRepository;
import com.example.shipment.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

/**
 * Creates the first administrator and, outside production, a small demo network.
 * Controlled by {@code app.seed.*}; in production it is off unless SEED_ADMIN=true and ADMIN_PASSWORD are set.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    static final String DEMO_DRIVER_EMAIL = "driver@example.com";
    static final String DEMO_DRIVER_PASSWORD = "Driver@12345";
    static final String DEMO_DISPATCHER_EMAIL = "dispatcher@example.com";
    static final String DEMO_DISPATCHER_PASSWORD = "Dispatch@12345";

    private final AppProperties properties;
    private final UserAccountRepository users;
    private final StaffRepository staff;
    private final HubRepository hubs;
    private final RouteEdgeRepository edges;
    private final VehicleRepository vehicles;
    private final PasswordEncoder encoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AppProperties.Seed seed = properties.seed();
        if (!seed.enabled()) {
            return;
        }
        seedAdmin(seed);
        if (seed.demoData()) {
            seedDemoData();
        }
    }

    private void seedAdmin(AppProperties.Seed seed) {
        if (users.existsByEmailIgnoreCase(seed.adminEmail())) {
            return;
        }
        if (!StringUtils.hasText(seed.adminPassword()) || seed.adminPassword().length() < 8) {
            throw new IllegalStateException("app.seed.admin-password (ADMIN_PASSWORD) must be at least 8 characters");
        }
        users.save(new UserAccount(seed.adminEmail(), encoder.encode(seed.adminPassword()), Role.ADMIN, null));
        log.info("Created administrator account {}", seed.adminEmail());
    }

    private void seedDemoData() {
        if (hubs.count() > 0) {
            return;
        }
        Hub hyderabad = hubs.save(new Hub("Hyderabad Central Warehouse", HubType.WAREHOUSE, "Hyderabad", new BigDecimal("50000")));
        Hub warangal = hubs.save(new Hub("Warangal Hub", HubType.HUB, "Warangal", new BigDecimal("20000")));
        Hub karimnagar = hubs.save(new Hub("Karimnagar Hub", HubType.HUB, "Karimnagar", new BigDecimal("15000")));
        Hub khammam = hubs.save(new Hub("Khammam Hub", HubType.HUB, "Khammam", new BigDecimal("12000")));

        connect(hyderabad, warangal, "148", 180);
        connect(hyderabad, karimnagar, "165", 210);
        connect(warangal, karimnagar, "70", 90);
        connect(warangal, khammam, "120", 150);
        connect(hyderabad, khammam, "200", 260);

        vehicles.save(new Truck("TS09TR1001"));
        vehicles.save(new Van("TS09VN2001"));
        vehicles.save(new Bike("TS09BK3001"));

        Driver driver = staff.save(new Driver("Ravi Kumar", DEMO_DRIVER_EMAIL, "9876543210", "TS0920190001234"));
        users.save(new UserAccount(DEMO_DRIVER_EMAIL, encoder.encode(DEMO_DRIVER_PASSWORD), Role.DRIVER, driver));
        Driver secondDriver = staff.save(new Driver("Anil Reddy", "driver2@example.com", "9876501234", "TS0920200005678"));
        users.save(new UserAccount("driver2@example.com", encoder.encode(DEMO_DRIVER_PASSWORD), Role.DRIVER, secondDriver));
        Dispatcher dispatcher = staff.save(new Dispatcher("Priya Sharma", DEMO_DISPATCHER_EMAIL, "9123456780"));
        users.save(new UserAccount(DEMO_DISPATCHER_EMAIL, encoder.encode(DEMO_DISPATCHER_PASSWORD), Role.DISPATCHER, dispatcher));

        staff.save(new Loader("Mahesh Yadav", "loader@example.com", "9000012345"));

        log.info("Demo data created: 4 hubs, 10 roads, 3 vehicles, 2 drivers, 1 dispatcher, 1 loader");
    }

    /** Roads run both ways, so each pair gets two directed edges. */
    private void connect(Hub a, Hub b, String distanceKm, int etaMinutes) {
        BigDecimal distance = new BigDecimal(distanceKm);
        edges.save(new RouteEdge(a, b, distance, etaMinutes));
        edges.save(new RouteEdge(b, a, distance, etaMinutes));
    }
}
