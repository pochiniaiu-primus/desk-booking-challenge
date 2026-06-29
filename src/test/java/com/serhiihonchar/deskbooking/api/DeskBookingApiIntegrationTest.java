package com.serhiihonchar.deskbooking.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@SqlConfig(transactionMode = SqlConfig.TransactionMode.ISOLATED)
@Sql(
        statements = "DELETE FROM reservations WHERE booking_date = DATE '2099-12-31'",
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD
)
@Sql(
        statements = "DELETE FROM reservations WHERE booking_date = DATE '2099-12-31'",
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
)
class DeskBookingApiIntegrationTest {

    private static final String USER_HEADER = "X-User-Id";
    private static final String USER_SERHII = "integration-test-serhii";
    private static final String USER_ANOTHER = "integration-test-another-user";

    // A far future date keeps integration tests isolated from manual test data.
    // The @Sql cleanup removes only reservations created for this test date.
    private static final LocalDate TEST_BOOKING_DATE = LocalDate.of(2099, 12, 31);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void searchAvailableDesks_returnsBadRequest_whenDateIsMissing() throws Exception {
        mockMvc.perform(get("/api/desks"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Required request parameter 'date' is missing."))
                .andExpect(jsonPath("$.path").value("/api/desks"));
    }

    @Test
    void getDeskById_returnsNotFound_whenDeskDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/desks/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Desk with id 999999 was not found."))
                .andExpect(jsonPath("$.path").value("/api/desks/999999"));
    }

    @Test
    void getUserReservations_returnsOnlyCurrentUserReservations() throws Exception {
        createReservation(USER_SERHII, 1L);
        createReservation(USER_ANOTHER, 2L);

        mockMvc.perform(get("/api/reservations")
                        .header(USER_HEADER, USER_SERHII))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].userId").value(USER_SERHII))
                .andExpect(jsonPath("$.content[0].desk.id").value(1))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"));
    }

    @Test
    void createReservation_returnsConflict_whenDeskIsAlreadyReserved() throws Exception {
        createReservation(USER_SERHII, 1L);

        String requestBody = reservationRequestBody(1L);

        mockMvc.perform(post("/api/reservations")
                        .header(USER_HEADER, USER_ANOTHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Desk is already reserved for this date."))
                .andExpect(jsonPath("$.path").value("/api/reservations"));
    }

    @Test
    void reservationLifecycle_blocksDeskAndMakesItAvailableAgainAfterCancellation() throws Exception {
        long reservationId = createReservation(USER_SERHII, 1L);

        JsonNode desksAfterReservation = getAvailableDesksForTestDate();

        assertThat(desksAfterReservation.path("totalElements").asLong()).isEqualTo(11);
        assertThat(extractDeskIds(desksAfterReservation)).doesNotContain(1L);

        mockMvc.perform(patch("/api/reservations/{id}/cancel", reservationId)
                        .header(USER_HEADER, USER_SERHII))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(reservationId))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").isNotEmpty());

        JsonNode desksAfterCancellation = getAvailableDesksForTestDate();

        assertThat(desksAfterCancellation.path("totalElements").asLong()).isEqualTo(12);
        assertThat(extractDeskIds(desksAfterCancellation)).contains(1L);
    }

    private long createReservation(String userId, long deskId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/reservations")
                        .header(USER_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservationRequestBody(deskId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.bookingDate").value(TEST_BOOKING_DATE.toString()))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.desk.id").value(deskId))
                .andReturn();

        JsonNode responseBody = objectMapper.readTree(result.getResponse().getContentAsString());

        return responseBody.path("id").asLong();
    }

    private JsonNode getAvailableDesksForTestDate() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/desks")
                        .param("date", TEST_BOOKING_DATE.toString()))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private Set<Long> extractDeskIds(JsonNode pageResponse) {
        Set<Long> deskIds = new HashSet<>();

        for (JsonNode deskNode : pageResponse.path("content")) {
            deskIds.add(deskNode.path("id").asLong());
        }

        return deskIds;
    }

    private String reservationRequestBody(long deskId) {
        return """
                {
                    "deskId": %d,
                    "bookingDate": "%s"
                }
                """.formatted(deskId, TEST_BOOKING_DATE);
    }
}