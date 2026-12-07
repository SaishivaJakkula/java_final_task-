# Shipment Tracking & Route Management System

A Spring Boot REST API for a logistics company that moves shipments between warehouses and hubs. A dispatcher
registers shipments, plans routes between hubs, assigns vehicles, drivers and loaders, and follows every shipment
until it is delivered. It also covers CSV import, a daily loading manifest, and reports generated in parallel.

**Stack:** Java 21 · Spring Boot 3.4 · Spring Data JPA (Hibernate) · PostgreSQL 16 · Flyway · Spring Security with JWT ·
springdoc OpenAPI (Swagger) · JUnit 5, Mockito, Testcontainers · Maven · Docker

---

## 1. Run it

### Option A: Docker (easiest, nothing to install except Docker)

```bash
docker compose up --build
```

This starts PostgreSQL and the API on http://localhost:8080 with demo data. Stop it with `Ctrl+C`; run
`docker compose down -v` to delete the database as well.

### Option B: Local PostgreSQL + Maven

Requirements: JDK 21, Maven 3.9+, PostgreSQL 14+.

```bash
# 1. Create the database (once)
psql -U postgres -c "CREATE DATABASE shipment_db;"

# 2. Run (dev profile is the default; tables are created by Flyway on first start)
mvn spring-boot:run

# If your PostgreSQL user/password are not postgres/postgres:
DB_USERNAME=myuser DB_PASSWORD=mypassword mvn spring-boot:run
```

On Windows PowerShell use `$env:DB_PASSWORD="mypassword"; mvn spring-boot:run`.

Or build a JAR and run it:

```bash
mvn clean package
java -jar target/shipment-tracking-system-1.0.0.jar
```

### Check it is up

- Health: http://localhost:8080/actuator/health → `{"status":"UP"}`
- Swagger UI: http://localhost:8080/swagger-ui.html

## 2. Demo logins (dev profile only)

| Role       | Email                    | Password        |
|------------|--------------------------|-----------------|
| Admin      | `admin@example.com`      | `Admin@12345`   |
| Dispatcher | `dispatcher@example.com` | `Dispatch@12345`|
| Driver     | `driver@example.com`     | `Driver@12345`  |
| Driver     | `driver2@example.com`    | `Driver@12345`  |

Demo data: 1 warehouse and 3 hubs (Hyderabad, Warangal, Karimnagar, Khammam), roads between them in both
directions, one truck, van and bike, and a loader (loaders have no login). None of this is created in production.

**In Swagger:** call `POST /api/auth/login`, copy the `token`, click **Authorize** and paste it
(Swagger adds the `Bearer ` prefix for you).

## 3. Try the main flow

Import `postman/Shipment-Tracking-API.postman_collection.json` into Postman and run the collection top to bottom
(43 requests, all with assertions). Or with curl:

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@example.com","password":"Admin@12345"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -s "localhost:8080/api/routes/plan?sourceHubId=1&destinationHubId=4&optimizeBy=DISTANCE" -H "Authorization: Bearer $TOKEN"

curl -s -X POST localhost:8080/api/shipments -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"sender":"Sai","receiver":"Customer One","weightKg":12.5,"priority":"HIGH","sourceHubId":1,"destinationHubId":2}'
```

## 4. API

| Method | Path | Who | What |
|---|---|---|---|
| POST | `/api/auth/login` | public | Log in, get a JWT |
| GET | `/api/auth/me` | any | Current user |
| POST / GET | `/api/hubs`, `/api/hubs/{id}` | admin / admin, dispatcher | Warehouses and hubs (`type`: WAREHOUSE or HUB) |
| POST / GET | `/api/routes/edges` | admin / admin, dispatcher | One-way roads between hubs (distance, ETA) |
| GET | `/api/routes/plan?sourceHubId=&destinationHubId=&optimizeBy=` | admin, dispatcher | Preview best route: `DISTANCE` (shortest, cheapest) or `TIME` (fastest) |
| POST / GET | `/api/routes`, `/api/routes/{id}` | admin, dispatcher (+ driver for one route) | Save a planned route; view its ordered stops |
| POST / GET | `/api/vehicles`, `/api/vehicles/{id}` | admin / admin, dispatcher | Trucks, vans, bikes |
| PATCH | `/api/vehicles/{id}/active?active=false` | admin | Take a vehicle out of service |
| POST / GET | `/api/staff`, `/api/staff?type=LOADER` | admin / admin, dispatcher | Drivers, dispatchers (with logins) and loaders |
| PATCH | `/api/staff/{id}/deactivate` | admin | Deactivate staff and any login |
| POST | `/api/shipments` | admin, dispatcher | Create; route and expected delivery are planned |
| GET | `/api/shipments?status=&page=&size=&sort=&direction=` | admin, dispatcher | Paged list |
| GET | `/api/shipments/{trackingId}` | admin, dispatcher, own driver | One shipment |
| GET | `/api/shipments/assigned-to-me` | driver | Driver's own shipments |
| POST | `/api/shipments/{trackingId}/assign` | admin, dispatcher | Assign vehicle, driver and (optional) loader |
| PATCH | `/api/shipments/{trackingId}/status` | admin, dispatcher, own driver | Next lifecycle step |
| GET | `/api/tracking/{trackingId}` | public | Status and history, no personal data |
| GET | `/api/reports/daily?date=` | admin, dispatcher | Summary (4 reports run in parallel) |
| GET | `/api/reports/delayed`, `/vehicle-loads`, `/deliveries-by-city` | admin, dispatcher | Individual reports |
| POST | `/api/imports/shipments` (multipart `file`) | admin, dispatcher | CSV bulk import |
| GET | `/api/manifests/daily?date=` | admin, dispatcher | Loading manifest as CSV |

**Every list endpoint is paged and sortable:** `?page=0&size=20&sort=<field>&direction=ASC|DESC`
(size 1–100; each endpoint accepts only its own whitelisted sort fields, otherwise 400).

Every error has the same JSON shape:

```json
{
  "timestamp": "2026-12-07T06:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed for 2 field(s)",
  "path": "/api/shipments",
  "fieldErrors": [
    {"field": "sender", "message": "must not be blank"},
    {"field": "weightKg", "message": "must be greater than 0"}
  ]
}
```

| Situation | Status |
|---|---|
| Invalid field, malformed JSON, wrong parameter type, bad paging | 400 |
| Missing/invalid/expired token, wrong password | 401 |
| Role not allowed, driver touching another driver's shipment | 403 |
| Unknown ID or URL | 404 |
| Duplicate, invalid status change, concurrent edit | 409 |
| Business rule broken (vehicle over capacity, inactive driver) | 422 |
| Unexpected error (details only in the server log, with a reference ID) | 500 |

## 5. Business rules

**Lifecycle**

```
CREATED --assign--> PACKED --> IN_TRANSIT --> OUT_FOR_DELIVERY --> DELIVERED
                                   |                 |
                                   +----> FAILED <---+
```

- Creating a shipment plans the best route (Dijkstra over the hub graph, by distance unless `optimizeBy: TIME`)
  and saves it as a `Route` with ordered `RouteStop`s. If no route exists, the request is rejected with 404 and
  "No route exists from X to Y", and nothing is saved.
  **Expected delivery = created time + route ETA + handling buffer (24 h, configurable).**
- Only a `CREATED` shipment can be assigned. Assignment checks: vehicle, driver and loader active; parcel within
  the vehicle type's limit (bike ≤ 10 kg, van ≤ 500 kg); enough free capacity (`VehicleCapacityExceededException`);
  the driver is not on another active route (`DriverUnavailableException`): a driver may carry several
  shipments together only on the same vehicle between the same two hubs; and the vehicle is not already with
  another driver.
- Assigning updates the vehicle load, the shipment status and the tracking history **in one transaction**:
  all three change, or none do.
- Trip cost = vehicle type's base charge + cost per km × route distance (truck ₹18/km, van ₹12/km, bike ₹4/km).
- `DELIVERED` or `FAILED` releases the parcel's weight from the vehicle.
- Every change writes a tracking event (who, when, where).
- A shipment is **delayed** when the current time is past its expected delivery and it is not yet delivered or failed.
- Reports: delayed shipments are sorted by priority, then weight (heaviest first); vehicle loads by utilisation;
  deliveries per city by count; the manifest by vehicle, then priority and weight. `/api/reports/daily` runs four
  report queries at the same time on a dedicated thread pool (`@Async` + `CompletableFuture`).

**Concurrency:** assignment and status changes lock rows with `SELECT ... FOR UPDATE` in a fixed order
(shipment → vehicle → driver), so concurrent requests queue instead of overbooking a vehicle, and cannot deadlock.
Entities also carry a `@Version` column; a lost race returns 409.

**Object-oriented design:** `Vehicle` is abstract; `Truck`, `Van` and `Bike` decide their parcel limit and base
charge, and shared logic (capacity, trip cost = base charge + cost per km × distance) lives in the parent.
`Staff` is abstract with `Driver`, `Dispatcher` and `Loader`. `VehicleType` creates the right subclass, and
`RouteCriterion` supplies the edge weight for route planning, so neither needs a `switch`.

## 6. How the brief is covered

| Requirement | Where |
|---|---|
| Staff: abstract `Staff` → `Driver`, `Loader`, `Dispatcher` | `entity/Staff.java` and subclasses (single-table inheritance) |
| Vehicles: abstract `Vehicle` → `Truck`, `Van`, `Bike` with capacity and cost per km | `entity/Vehicle.java` and subclasses |
| Warehouse / Hub with city and capacity | `entity/Hub.java` (`HubType`) |
| Route and RouteStop with distance and ETA | `entity/Route.java`, `entity/RouteStop.java`, `RouteService` |
| Lifecycle with invalid jumps rejected, tracking event on every change, public history | `ShipmentStatus`, `ShipmentService`, `/api/tracking/{id}` |
| Shortest/fastest route, clear "no route" | `RouteService.findBestRoute`, `RouteNotFoundException` |
| Capacity check, driver on two active routes rejected, cost per km by type | `ShipmentService.checkCanAssign`, `Vehicle.estimateTripCost` |
| CSV import, daily manifest, concurrent reports sorted by priority/weight | `CsvImportService`, `ManifestService`, `ReportService` + `DailyReportService` |
| PostgreSQL; assignment is all-or-nothing | Flyway `V1__create_schema.sql`; `@Transactional` + row locks |
| Validation, consistent errors, logging, Swagger, paging and sorting | DTO annotations, `GlobalExceptionHandler`, SLF4J, springdoc, `PageRequests` |
| JWT login, roles ADMIN / DISPATCHER / DRIVER, public tracking | `security/*`, `@PreAuthorize` on each endpoint |
| Dev / QA / Prod config, single runnable JAR | `application-*.yml`, `mvn package` |
| Custom exceptions | `exception/*` (`VehicleCapacityExceededException`, `DriverUnavailableException`, `InvalidStatusTransitionException`, `RouteNotFoundException`, ...) |

## 7. Project structure

```
src/main/java/com/example/shipment
├── config       AppProperties (typed, validated settings), async pool, clock, OpenAPI, demo data
├── controller   REST endpoints only: validation, roles, HTTP mapping
├── dto          Request/response records (entities are never returned directly)
├── entity       JPA entities and enums with their own rules (lifecycle, vehicle capacity)
├── exception    Exception types and the global handler
├── repository   Spring Data repositories, JPQL queries, row locks
├── security     JWT service and filter, security config, JSON 401/403
├── service      Business logic and transactions
└── util         CSV reader/writer
src/main/resources/db/migration   Flyway SQL migrations (the only place the schema is defined)
```

## 8. Configuration and profiles

| Profile | Purpose | Notes |
|---|---|---|
| `dev` (default) | Local development | Demo data and logins, SQL logging, dev JWT secret |
| `qa` | Test environment | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_PASSWORD` required |
| `prod` | Production | No defaults, no demo data, Swagger off, logs to file |

Choose with `SPRING_PROFILES_ACTIVE=prod`. In production, create the first admin once with
`SEED_ADMIN=true ADMIN_PASSWORD=<strong password>`, then remove `SEED_ADMIN`.
The app refuses to start if `JWT_SECRET` is shorter than 32 characters.

Schema changes: add a new file `src/main/resources/db/migration/V2__description.sql`. Never edit an applied migration.

## 9. Tests

```bash
mvn test
```

| Test | Type | Covers |
|---|---|---|
| `ShipmentStatusTest`, `VehicleTest` | Unit | Lifecycle rules, capacity and cost per vehicle type |
| `RouteServiceTest` | Unit (Mockito) | Dijkstra by distance and by time, one-way roads, ordered stops, missing hubs |
| `ShipmentServiceTest` | Unit (Mockito) | Create, capacity and driver-route rules, load release, driver ownership |
| `CsvParserTest`, `CsvWriterTest` | Unit | Quotes, commas, newlines, formula injection |
| `JwtServiceTest` | Unit | Valid, expired, wrongly signed tokens |
| `ShipmentControllerTest` | Web slice (`@WebMvcTest`) | 400/401/403/409/500 responses and field errors |
| `ShipmentFlowIntegrationTest` | Integration (Testcontainers) | Real PostgreSQL + Flyway: full lifecycle, security, CSV import, async reports |

The integration test needs Docker running; without Docker it is skipped and the other tests still run.

## 10. Git workflow

`main` is always releasable. Each feature is built on its own branch and merged into `main` through a pull request
on GitHub. Suggested branches for this project:

| Branch | Contents |
|---|---|
| `feature/project-setup` | Maven, profiles, Flyway schema, entities |
| `feature/shipment-lifecycle` | Shipments, tracking, assignment rules |
| `feature/route-planning` | Hubs, roads, Dijkstra, Route/RouteStop |
| `feature/security` | JWT login, roles |
| `feature/reports-and-csv` | Reports, CSV import, manifest |

```bash
git switch -c feature/route-planning
git add <files> && git commit -m "feat(routes): plan shortest route with Dijkstra"
git push -u origin feature/route-planning
gh pr create --base main --title "Route planning" --body "Dijkstra over hub graph, Route/RouteStop entities, tests"
gh pr merge --merge          # after review
git switch main && git pull
```

Commit message prefixes: `feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`.
