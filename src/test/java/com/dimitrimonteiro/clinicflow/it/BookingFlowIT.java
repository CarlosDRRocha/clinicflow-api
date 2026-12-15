package com.dimitrimonteiro.clinicflow.it;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Booking flow against real PostgreSQL with the Flyway demo seed: login as admin@demo.clinic /
 * Demo123!, book the seeded professional, overlapping booking -> 409, and the DB exclusion
 * constraint rejects a direct overlapping INSERT that bypasses the service layer.
 */
class BookingFlowIT extends AbstractPostgresIT {

    // Seeded ids from db/seed/V2__demo_seed.sql
    private static final String PROFESSIONAL_ID = "dddddddd-dddd-dddd-dddd-dddddddddddd";
    private static final String PATIENT_ID = "ffffffff-ffff-ffff-ffff-ffffffffffff";
    private static final String TENANT_ID = "11111111-1111-1111-1111-111111111111";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired DataSource dataSource;

    private String login() throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                {"email": "admin@demo.clinic", "password": "Demo123!"}
                                """))
                        .andExpect(status().isOk())
                        .andReturn();
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asText();
    }

    private String booking(String start, String end) {
        return """
                {"professionalId": "%s", "patientId": "%s", "startsAt": "%s", "endsAt": "%s"}
                """
                .formatted(PROFESSIONAL_ID, PATIENT_ID, start, end);
    }

    @Test
    void bookingThenOverlapIsRejectedByServiceAndByDatabaseConstraint() throws Exception {
        String token = login();

        mockMvc.perform(
                        post("/api/v1/appointments")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(booking("2027-02-01T14:00:00Z", "2027-02-01T15:00:00Z")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        mockMvc.perform(
                        post("/api/v1/appointments")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(booking("2027-02-01T14:30:00Z", "2027-02-01T15:30:00Z")))
                .andExpect(status().isConflict());

        // Even bypassing the API/service, PostgreSQL's exclusion constraint
        // (excl_appointment_no_overlap) refuses the double-booking.
        assertThatThrownBy(
                        () -> {
                            try (Connection connection = dataSource.getConnection();
                                    PreparedStatement statement =
                                            connection.prepareStatement(
                                                    """
                         INSERT INTO appointments
                             (tenant_id, professional_id, patient_id, starts_at, ends_at, status)
                         VALUES (?::uuid, ?::uuid, ?::uuid,
                                 '2027-02-01T14:45:00Z'::timestamptz,
                                 '2027-02-01T15:45:00Z'::timestamptz, 'SCHEDULED')
                         """)) {
                                statement.setString(1, TENANT_ID);
                                statement.setString(2, PROFESSIONAL_ID);
                                statement.setString(3, PATIENT_ID);
                                statement.executeUpdate();
                            }
                        })
                .isInstanceOf(SQLException.class);
    }
}
