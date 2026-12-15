package com.dimitrimonteiro.clinicflow.appointment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class AppointmentDtos {

    private AppointmentDtos() {}

    public record CreateAppointmentRequest(
            @NotNull UUID professionalId,
            @NotNull UUID patientId,
            @NotNull Instant startsAt,
            @NotNull Instant endsAt,
            @Size(max = 500) String notes) {}

    public record AppointmentResponse(
            UUID id,
            UUID professionalId,
            UUID patientId,
            Instant startsAt,
            Instant endsAt,
            AppointmentStatus status,
            String notes,
            Instant createdAt) {

        static AppointmentResponse from(Appointment a) {
            return new AppointmentResponse(
                    a.getId(),
                    a.getProfessionalId(),
                    a.getPatientId(),
                    a.getStartsAt(),
                    a.getEndsAt(),
                    a.getStatus(),
                    a.getNotes(),
                    a.getCreatedAt());
        }
    }
}
