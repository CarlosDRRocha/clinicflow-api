package com.dimitrimonteiro.clinicflow.support;

import com.dimitrimonteiro.clinicflow.appointment.AppointmentDtos.CreateAppointmentRequest;
import com.dimitrimonteiro.clinicflow.auth.AuthenticatedUser;
import com.dimitrimonteiro.clinicflow.user.Role;
import java.time.Instant;
import java.util.UUID;

/**
 * Small test-data builders so tests state only what matters to them (tenant, role, time range)
 * instead of repeating constructor noise. All data is synthetic.
 */
public final class TestData {

    private TestData() {}

    public static AuthenticatedUser admin(UUID tenantId) {
        return new AuthenticatedUser(UUID.randomUUID(), tenantId, "admin@demo.clinic", Role.ADMIN);
    }

    public static AuthenticatedUser receptionist(UUID tenantId) {
        return new AuthenticatedUser(
                UUID.randomUUID(), tenantId, "reception@demo.clinic", Role.RECEPTIONIST);
    }

    public static CreateAppointmentRequest booking(
            UUID professionalId, UUID patientId, String startsAt, String endsAt) {
        return new CreateAppointmentRequest(
                professionalId, patientId, Instant.parse(startsAt), Instant.parse(endsAt), null);
    }
}
