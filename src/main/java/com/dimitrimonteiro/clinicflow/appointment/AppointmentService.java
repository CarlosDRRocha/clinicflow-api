package com.dimitrimonteiro.clinicflow.appointment;

import com.dimitrimonteiro.clinicflow.appointment.AppointmentDtos.AppointmentResponse;
import com.dimitrimonteiro.clinicflow.appointment.AppointmentDtos.CreateAppointmentRequest;
import com.dimitrimonteiro.clinicflow.auth.AuthenticatedUser;
import com.dimitrimonteiro.clinicflow.common.ConflictException;
import com.dimitrimonteiro.clinicflow.common.InvalidRequestException;
import com.dimitrimonteiro.clinicflow.common.NotFoundException;
import com.dimitrimonteiro.clinicflow.common.PageResponse;
import com.dimitrimonteiro.clinicflow.patient.PatientRepository;
import com.dimitrimonteiro.clinicflow.professional.ProfessionalRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private static final Duration MAX_DURATION = Duration.ofHours(8);

    private final AppointmentRepository appointments;
    private final ProfessionalRepository professionals;
    private final PatientRepository patients;

    public AppointmentService(
            AppointmentRepository appointments,
            ProfessionalRepository professionals,
            PatientRepository patients) {
        this.appointments = appointments;
        this.professionals = professionals;
        this.patients = patients;
    }

    @Transactional
    public AppointmentResponse book(AuthenticatedUser user, CreateAppointmentRequest request) {
        validateRange(request.startsAt(), request.endsAt());

        // Both lookups are tenant-scoped: referencing another clinic's
        // professional/patient id is indistinguishable from a missing id (404).
        professionals
                .findByIdAndTenantId(request.professionalId(), user.tenantId())
                .orElseThrow(() -> new NotFoundException("Professional"));
        patients.findByIdAndTenantId(request.patientId(), user.tenantId())
                .orElseThrow(() -> new NotFoundException("Patient"));

        if (appointments.existsOverlapping(
                user.tenantId(), request.professionalId(), request.startsAt(), request.endsAt())) {
            throw new ConflictException(
                    "Professional already has a scheduled appointment overlapping this time range");
        }

        Appointment saved =
                appointments.save(
                        new Appointment(
                                user.tenantId(),
                                request.professionalId(),
                                request.patientId(),
                                request.startsAt(),
                                request.endsAt(),
                                request.notes()));
        // Flush inside the transaction so a PostgreSQL exclusion-constraint
        // violation (concurrent booking race) surfaces here as a 409 via
        // GlobalExceptionHandler instead of failing after the response.
        appointments.flush();
        return AppointmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<AppointmentResponse> list(
            AuthenticatedUser user,
            UUID professionalId,
            AppointmentStatus status,
            Instant from,
            Instant to,
            Pageable pageable) {
        return PageResponse.from(
                appointments
                        .search(user.tenantId(), professionalId, status, from, to, pageable)
                        .map(AppointmentResponse::from));
    }

    @Transactional(readOnly = true)
    public AppointmentResponse get(AuthenticatedUser user, UUID id) {
        return AppointmentResponse.from(findInTenant(user, id));
    }

    @Transactional
    public AppointmentResponse cancel(AuthenticatedUser user, UUID id) {
        Appointment appointment = findInTenant(user, id);
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ConflictException("Appointment is already cancelled");
        }
        appointment.cancel();
        return AppointmentResponse.from(appointment);
    }

    private Appointment findInTenant(AuthenticatedUser user, UUID id) {
        return appointments
                .findByIdAndTenantId(id, user.tenantId())
                .orElseThrow(() -> new NotFoundException("Appointment"));
    }

    private void validateRange(Instant startsAt, Instant endsAt) {
        if (!endsAt.isAfter(startsAt)) {
            throw new InvalidRequestException("endsAt must be after startsAt");
        }
        if (Duration.between(startsAt, endsAt).compareTo(MAX_DURATION) > 0) {
            throw new InvalidRequestException("Appointment duration must not exceed 8 hours");
        }
    }
}
