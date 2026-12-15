package com.dimitrimonteiro.clinicflow.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dimitrimonteiro.clinicflow.appointment.AppointmentRepository;
import com.dimitrimonteiro.clinicflow.patient.Patient;
import com.dimitrimonteiro.clinicflow.patient.PatientRepository;
import com.dimitrimonteiro.clinicflow.professional.Professional;
import com.dimitrimonteiro.clinicflow.professional.ProfessionalRepository;
import com.dimitrimonteiro.clinicflow.tenant.Tenant;
import com.dimitrimonteiro.clinicflow.tenant.TenantRepository;
import com.dimitrimonteiro.clinicflow.user.AppUser;
import com.dimitrimonteiro.clinicflow.user.AppUserRepository;
import com.dimitrimonteiro.clinicflow.user.Role;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end API tests on H2 (PostgreSQL compatibility mode) so the suite runs without Docker. The
 * same flows run against real PostgreSQL + Flyway in the Testcontainers ITs under {@code it/}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ClinicFlowApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired TenantRepository tenants;
    @Autowired AppUserRepository users;
    @Autowired ProfessionalRepository professionals;
    @Autowired PatientRepository patients;
    @Autowired AppointmentRepository appointments;
    @Autowired PasswordEncoder passwordEncoder;

    private Tenant tenantA;
    private Tenant tenantB;
    private Professional professionalA;
    private Patient patientA;
    private Patient patientB;
    private String tokenA;
    private String tokenReceptionistA;

    @BeforeEach
    void setUp() throws Exception {
        appointments.deleteAll();
        patients.deleteAll();
        professionals.deleteAll();
        users.deleteAll();
        tenants.deleteAll();

        tenantA = tenants.save(new Tenant("Demo Clinic", "demo-clinic"));
        tenantB = tenants.save(new Tenant("Other Clinic", "other-clinic"));
        users.save(
                new AppUser(
                        tenantA.getId(),
                        "admin@demo.clinic",
                        passwordEncoder.encode("Demo123!"),
                        "Demo Admin",
                        Role.ADMIN));
        users.save(
                new AppUser(
                        tenantA.getId(),
                        "reception@demo.clinic",
                        passwordEncoder.encode("Demo123!"),
                        "Demo Receptionist",
                        Role.RECEPTIONIST));
        users.save(
                new AppUser(
                        tenantB.getId(),
                        "admin@other.clinic",
                        passwordEncoder.encode("Demo123!"),
                        "Other Admin",
                        Role.ADMIN));
        professionalA =
                professionals.save(
                        new Professional(tenantA.getId(), "Dr. Demo Silva", "Cardiology", null));
        patientA = patients.save(new Patient(tenantA.getId(), "Demo Patient One", null, null));
        patientB = patients.save(new Patient(tenantB.getId(), "Other Patient One", null, null));

        tokenA = login("admin@demo.clinic", "Demo123!");
        tokenReceptionistA = login("reception@demo.clinic", "Demo123!");
    }

    private String login(String email, String password) throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/api/v1/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                {"email": "%s", "password": "%s"}
                                """
                                                        .formatted(email, password)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.tokenType").value("Bearer"))
                        .andReturn();
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asText();
    }

    private String bookingBody(String professionalId, String patientId, String start, String end) {
        return """
                {"professionalId": "%s", "patientId": "%s", "startsAt": "%s", "endsAt": "%s"}
                """
                .formatted(professionalId, patientId, start, end);
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"email": "admin@demo.clinic", "password": "wrong-password"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/patients")).andExpect(status().isUnauthorized());
    }

    @Test
    void bookingFlowRejectsOverlapButAllowsBackToBackAndAfterCancel() throws Exception {
        String first =
                bookingBody(
                        professionalA.getId().toString(),
                        patientA.getId().toString(),
                        "2027-01-10T14:00:00Z",
                        "2027-01-10T15:00:00Z");
        MvcResult created =
                mockMvc.perform(
                                post("/api/v1/appointments")
                                        .header("Authorization", "Bearer " + tokenA)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(first))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.status").value("SCHEDULED"))
                        .andReturn();
        String appointmentId =
                objectMapper
                        .readTree(created.getResponse().getContentAsString())
                        .get("id")
                        .asText();

        // Overlapping slot for the same professional -> 409 ProblemDetail.
        mockMvc.perform(
                        post("/api/v1/appointments")
                                .header("Authorization", "Bearer " + tokenA)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        bookingBody(
                                                professionalA.getId().toString(),
                                                patientA.getId().toString(),
                                                "2027-01-10T14:30:00Z",
                                                "2027-01-10T15:30:00Z")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"));

        // Back-to-back ([14,15) then [15,16)) is not an overlap.
        mockMvc.perform(
                        post("/api/v1/appointments")
                                .header("Authorization", "Bearer " + tokenA)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        bookingBody(
                                                professionalA.getId().toString(),
                                                patientA.getId().toString(),
                                                "2027-01-10T15:00:00Z",
                                                "2027-01-10T16:00:00Z")))
                .andExpect(status().isCreated());

        // Cancelling frees the slot again.
        mockMvc.perform(
                        patch("/api/v1/appointments/" + appointmentId + "/cancel")
                                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(
                        post("/api/v1/appointments")
                                .header("Authorization", "Bearer " + tokenA)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(first))
                .andExpect(status().isCreated());
    }

    @Test
    void tenantACannotReadOrBookAgainstTenantBData() throws Exception {
        // Direct read of tenant B's patient with tenant A's token -> 404 (not 403:
        // existence of another clinic's records is not leaked).
        mockMvc.perform(
                        get("/api/v1/patients/" + patientB.getId())
                                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"));

        // List only ever contains the caller's tenant.
        mockMvc.perform(get("/api/v1/patients").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].fullName").value("Demo Patient One"));

        // Booking tenant A's professional for tenant B's patient -> 404.
        mockMvc.perform(
                        post("/api/v1/appointments")
                                .header("Authorization", "Bearer " + tokenA)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        bookingBody(
                                                professionalA.getId().toString(),
                                                patientB.getId().toString(),
                                                "2027-01-11T14:00:00Z",
                                                "2027-01-11T15:00:00Z")))
                .andExpect(status().isNotFound());
    }

    @Test
    void receptionistCannotCreateProfessional() throws Exception {
        mockMvc.perform(
                        post("/api/v1/professionals")
                                .header("Authorization", "Bearer " + tokenReceptionistA)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"fullName": "Dr. New", "specialty": "Pediatrics"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void validationErrorsAreProblemDetailWithFieldErrors() throws Exception {
        mockMvc.perform(
                        post("/api/v1/patients")
                                .header("Authorization", "Bearer " + tokenA)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {"fullName": "", "email": "not-an-email"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }
}
