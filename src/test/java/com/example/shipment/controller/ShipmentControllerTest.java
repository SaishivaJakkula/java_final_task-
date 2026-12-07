package com.example.shipment.controller;

import com.example.shipment.config.AppProperties;
import com.example.shipment.dto.shipment.ShipmentResponse;
import com.example.shipment.entity.Priority;
import com.example.shipment.entity.ShipmentStatus;
import com.example.shipment.exception.ConflictException;
import com.example.shipment.repository.UserAccountRepository;
import com.example.shipment.security.JsonSecurityErrorHandlers;
import com.example.shipment.security.JwtService;
import com.example.shipment.security.SecurityConfig;
import com.example.shipment.service.ShipmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web layer only: request validation, security rules and error format. The service is mocked. */
@WebMvcTest(ShipmentController.class)
@Import({SecurityConfig.class, JsonSecurityErrorHandlers.class})
@EnableConfigurationProperties(AppProperties.class)
class ShipmentControllerTest {

    private static final String VALID_BODY = """
            {"sender":"Sai","receiver":"Customer One","weightKg":12.5,"priority":"HIGH",
             "sourceHubId":1,"destinationHubId":2}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ShipmentService shipmentService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private UserAccountRepository userAccountRepository;

    @Test
    void rejectsRequestsWithoutToken() throws Exception {
        mvc.perform(get("/api/shipments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/shipments"));
    }

    @Test
    @WithMockUser(username = "driver@example.com", roles = "DRIVER")
    void driversCannotCreateShipments() throws Exception {
        mvc.perform(post("/api/shipments").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(shipmentService);
    }

    @Test
    @WithMockUser(username = "dispatcher@example.com", roles = "DISPATCHER")
    void createsShipment() throws Exception {
        when(shipmentService.create(any(), eq("dispatcher@example.com"))).thenReturn(sampleResponse());

        mvc.perform(post("/api/shipments").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingId").value("SHP-20261207-AAAAAA"))
                .andExpect(jsonPath("$.sourceHub.city").value("Hyderabad"));
    }

    @Test
    @WithMockUser(roles = "DISPATCHER")
    void reportsEveryInvalidField() throws Exception {
        String body = """
                {"sender":"","receiver":"R","weightKg":-1,"priority":"HIGH","sourceHubId":1}
                """;
        mvc.perform(post("/api/shipments").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(3))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("destinationHubId"))
                .andExpect(jsonPath("$.fieldErrors[1].field").value("sender"))
                .andExpect(jsonPath("$.fieldErrors[2].field").value("weightKg"));
    }

    @Test
    @WithMockUser(roles = "DISPATCHER")
    void malformedJsonAndUnknownEnumAre400Not500() throws Exception {
        mvc.perform(post("/api/shipments").contentType(MediaType.APPLICATION_JSON).content("{bad json"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/shipments").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.replace("HIGH", "SUPERFAST")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "DISPATCHER")
    void badPagingAndFilterValuesAre400() throws Exception {
        mvc.perform(get("/api/shipments").param("size", "1000")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/shipments").param("sort", "password")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/shipments").param("status", "LOST")).andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "dispatcher@example.com", roles = "DISPATCHER")
    void businessConflictsBecome409() throws Exception {
        when(shipmentService.changeStatus(eq("SHP-1"), any(), any()))
                .thenThrow(new ConflictException("Invalid status change CREATED -> DELIVERED"));

        mvc.perform(patch("/api/shipments/SHP-1/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Invalid status change CREATED -> DELIVERED"));
    }

    @Test
    @WithMockUser(roles = "DISPATCHER")
    void unexpectedErrorsDoNotLeakDetails() throws Exception {
        when(shipmentService.get(any(), any())).thenThrow(new IllegalStateException("SQL: secret table name"));

        mvc.perform(get("/api/shipments/SHP-1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Something went wrong")));
    }

    private static ShipmentResponse sampleResponse() {
        return new ShipmentResponse("SHP-20261207-AAAAAA", "Sai", "Customer One", new BigDecimal("12.5"),
                Priority.HIGH, ShipmentStatus.CREATED,
                new ShipmentResponse.HubSummary(1L, "Hyderabad Hub", "Hyderabad"),
                new ShipmentResponse.HubSummary(2L, "Warangal Hub", "Warangal"),
                7L, new BigDecimal("148"), 180, Instant.parse("2026-12-08T09:00:00Z"), null,
                Instant.parse("2026-12-07T06:00:00Z"), null);
    }
}
