package com.dimitrimonteiro.clinicflow.it;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Tenant isolation against real PostgreSQL with the Flyway demo seed: the Demo Clinic admin must
 * not see Other Clinic records. Cross-tenant reads return 404 (existence is not leaked), lists stay
 * tenant-scoped.
 */
class TenantIsolationIT extends AbstractPostgresIT {

    // Seeded Other Clinic ids from db/seed/V2__demo_seed.sql
    private static final String OTHER_PATIENT_ID = "99999999-9999-9999-9999-999999999999";
    private static final String OTHER_PROFESSIONAL_ID = "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String loginAsDemoAdmin() throws Exception {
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

    @Test
    void tenantACannotReadTenantBRecords() throws Exception {
        String token = loginAsDemoAdmin();

        mockMvc.perform(
                        get("/api/v1/patients/" + OTHER_PATIENT_ID)
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        get("/api/v1/professionals/" + OTHER_PROFESSIONAL_ID)
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/patients").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.fullName == 'Other Patient One')]").isEmpty());
    }
}
