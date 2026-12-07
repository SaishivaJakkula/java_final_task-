package com.example.shipment.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full stack against a real PostgreSQL in Docker: Flyway migrations, JPA mappings (ddl-auto=validate),
 * security, and the complete shipment lifecycle. Skipped automatically when Docker is not available.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class ShipmentFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @Test
    void fullShipmentLifecycle() throws Exception {
        String admin = login("admin@example.com", "Admin@12345");

        JsonNode route = call(get("/api/routes/plan?sourceHubId=1&destinationHubId=4"), admin, 200);
        assertThat(route.get("stops").size()).isGreaterThanOrEqualTo(2);

        JsonNode created = call(post("/api/shipments").contentType(MediaType.APPLICATION_JSON).content("""
                {"sender":"Sai","receiver":"Customer One","weightKg":250,"priority":"HIGH",
                 "sourceHubId":1,"destinationHubId":2}
                """), admin, 201);
        String trackingId = created.get("trackingId").asText();
        assertThat(created.get("status").asText()).isEqualTo("CREATED");
        JsonNode savedRoute = call(get("/api/routes/" + created.get("routeId").asLong()), admin, 200);
        assertThat(savedRoute.get("stops").get(0).get("hub").asText()).isEqualTo("Hyderabad Central Warehouse");
        long loaderId = idWhere(call(get("/api/staff?type=LOADER"), admin, 200).get("content"), "email", "loader@example.com");

        long truckId = idWhere(call(get("/api/vehicles"), admin, 200).get("content"), "type", "TRUCK");
        long driverId = idWhere(call(get("/api/staff?type=DRIVER"), admin, 200).get("content"), "email", "driver@example.com");

        JsonNode packed = call(post("/api/shipments/" + trackingId + "/assign").contentType(MediaType.APPLICATION_JSON)
                .content("{\"vehicleId\":" + truckId + ",\"driverId\":" + driverId + ",\"loaderId\":" + loaderId + "}"), admin, 200);
        assertThat(packed.get("status").asText()).isEqualTo("PACKED");
        assertThat(packed.get("assignment").get("loaderName").asText()).isEqualTo("Mahesh Yadav");

        // Assigning again must fail: the shipment is no longer CREATED.
        call(post("/api/shipments/" + trackingId + "/assign").contentType(MediaType.APPLICATION_JSON)
                .content("{\"vehicleId\":" + truckId + ",\"driverId\":" + driverId + "}"), admin, 409);

        // The assigned driver moves it along; skipping a step is refused.
        String driver = login("driver@example.com", "Driver@12345");
        call(patch("/api/shipments/" + trackingId + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DELIVERED\"}"), driver, 409);
        for (String next : new String[]{"IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED"}) {
            call(patch("/api/shipments/" + trackingId + "/status").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"" + next + "\"}"), driver, 200);
        }

        // Another driver can neither see nor change it.
        String otherDriver = login("driver2@example.com", "Driver@12345");
        call(get("/api/shipments/" + trackingId), otherDriver, 403);

        // Capacity is released after delivery.
        JsonNode truck = call(get("/api/vehicles/" + truckId), admin, 200);
        assertThat(truck.get("currentLoadKg").decimalValue()).isZero();

        // Public tracking needs no login and hides personal data.
        JsonNode tracking = call(get("/api/tracking/" + trackingId), null, 200);
        assertThat(tracking.get("events").size()).isEqualTo(5);
        assertThat(tracking.has("sender")).isFalse();
    }

    @Test
    void securityAndErrorResponses() throws Exception {
        call(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@example.com\",\"password\":\"wrong-password\"}"), null, 401);
        call(get("/api/shipments"), null, 401);
        call(get("/api/shipments"), "not-a-token", 401);

        String driver = login("driver@example.com", "Driver@12345");
        call(post("/api/hubs").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"X\",\"type\":\"HUB\",\"city\":\"Y\",\"capacityKg\":10}"), driver, 403);
        call(multipart("/api/imports/shipments").file(csv("x")), driver, 403);

        String admin = login("admin@example.com", "Admin@12345");
        call(get("/api/shipments/NOPE"), admin, 404);
        call(get("/api/does-not-exist"), admin, 404);
        call(post("/api/hubs").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Warangal Hub\",\"type\":\"HUB\",\"city\":\"Warangal\",\"capacityKg\":10}"), admin, 409);
    }

    @Test
    void csvImportReportsBadRowsAndKeepsGoodOnes() throws Exception {
        String admin = login("admin@example.com", "Admin@12345");
        String content = """
                sender,receiver,weightKg,priority,sourceHubId,destinationHubId
                "Rao, K.",Customer A,10,NORMAL,1,2
                Bad Weight,Customer B,abc,LOW,1,2
                Unknown Hub,Customer C,5,HIGH,1,999
                Bad Priority,Customer D,5,SUPERFAST,1,2
                """;
        JsonNode result = call(multipart("/api/imports/shipments").file(csv(content)), admin, 200);
        assertThat(result.get("imported").asInt()).isEqualTo(1);
        assertThat(result.get("failed").asInt()).isEqualTo(3);
        assertThat(result.get("errors").get(0).get("row").asInt()).isEqualTo(3);
    }

    @Test
    void asyncReportsWork() throws Exception {
        String admin = login("admin@example.com", "Admin@12345");
        MvcResult pending = mvc.perform(get("/api/reports/daily").header(HttpHeaders.AUTHORIZATION, "Bearer " + admin))
                .andExpect(request().asyncStarted())
                .andReturn();
        MvcResult done = mvc.perform(asyncDispatch(pending)).andExpect(status().isOk()).andReturn();
        JsonNode report = json.readTree(done.getResponse().getContentAsString());
        assertThat(report.has("vehicleLoads")).isTrue();
        assertThat(report.get("vehicleLoads").size()).isGreaterThanOrEqualTo(3);
    }

    private static MockMultipartFile csv(String content) {
        return new MockMultipartFile("file", "shipments.csv", "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    private String login(String email, String password) throws Exception {
        JsonNode body = call(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"), null, 200);
        return body.get("token").asText();
    }

    private JsonNode call(MockHttpServletRequestBuilder request, String token, int expectedStatus) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        MvcResult result = mvc.perform(request).andExpect(status().is(expectedStatus)).andReturn();
        String body = result.getResponse().getContentAsString();
        return body.isBlank() ? json.createObjectNode() : json.readTree(body);
    }

    private static long idWhere(JsonNode array, String field, String value) {
        for (JsonNode node : array) {
            if (value.equals(node.get(field).asText())) {
                return node.get("id").asLong();
            }
        }
        throw new AssertionError("No element with " + field + "=" + value);
    }
}
