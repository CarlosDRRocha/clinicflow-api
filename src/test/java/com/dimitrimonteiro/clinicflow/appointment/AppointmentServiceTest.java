package com.dimitrimonteiro.clinicflow.appointment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dimitrimonteiro.clinicflow.appointment.AppointmentDtos.CreateAppointmentRequest;
import com.dimitrimonteiro.clinicflow.auth.AuthenticatedUser;
import com.dimitrimonteiro.clinicflow.common.ConflictException;
import com.dimitrimonteiro.clinicflow.common.InvalidRequestException;
import com.dimitrimonteiro.clinicflow.common.NotFoundException;
import com.dimitrimonteiro.clinicflow.patient.Patient;
import com.dimitrimonteiro.clinicflow.patient.PatientRepository;
import com.dimitrimonteiro.clinicflow.professional.Professional;
import com.dimitrimonteiro.clinicflow.professional.ProfessionalRepository;
import com.dimitrimonteiro.clinicflow.support.TestData;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock AppointmentRepository appointments;
    @Mock ProfessionalRepository professionals;
    @Mock PatientRepository patients;

    private AppointmentService service;
    private final UUID tenantId = UUID.randomUUID();
    private final UUID professionalId = UUID.randomUUID();
    private final UUID patientId = UUID.randomUUID();
    private AuthenticatedUser user;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(appointments, professionals, patients);
        user = TestData.admin(tenantId);
    }

    private CreateAppointmentRequest request(Instant start, Instant end) {
        return new CreateAppointmentRequest(professionalId, patientId, start, end, null);
    }

    @Test
    void overlappingBookingIsRejectedWithConflict() {
        Instant start = Instant.parse("2027-01-10T14:00:00Z");
        Instant end = Instant.parse("2027-01-10T15:00:00Z");
        when(professionals.findByIdAndTenantId(professionalId, tenantId))
                .thenReturn(
                        Optional.of(new Professional(tenantId, "Dr. Demo", "Cardiology", null)));
        when(patients.findByIdAndTenantId(patientId, tenantId))
                .thenReturn(Optional.of(new Patient(tenantId, "Demo Patient", null, null)));
        when(appointments.existsOverlapping(tenantId, professionalId, start, end)).thenReturn(true);

        assertThatThrownBy(() -> service.book(user, request(start, end)))
                .isInstanceOf(ConflictException.class);
        verify(appointments, never()).save(any());
    }

    @Test
    void professionalFromAnotherTenantIsNotFound() {
        Instant start = Instant.parse("2027-01-10T14:00:00Z");
        Instant end = Instant.parse("2027-01-10T15:00:00Z");
        // Repository is tenant-scoped, so a foreign id looks exactly like a missing one.
        when(professionals.findByIdAndTenantId(professionalId, tenantId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.book(user, request(start, end)))
                .isInstanceOf(NotFoundException.class);
        verify(appointments, never()).save(any());
    }

    @Test
    void endBeforeStartIsRejected() {
        Instant start = Instant.parse("2027-01-10T15:00:00Z");
        Instant end = Instant.parse("2027-01-10T14:00:00Z");

        assertThatThrownBy(() -> service.book(user, request(start, end)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("endsAt must be after startsAt");
    }
}
