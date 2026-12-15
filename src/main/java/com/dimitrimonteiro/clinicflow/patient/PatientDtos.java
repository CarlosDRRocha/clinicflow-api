package com.dimitrimonteiro.clinicflow.patient;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class PatientDtos {

    private PatientDtos() {}

    public record PatientRequest(
            @NotBlank @Size(max = 160) String fullName,
            @Email @Size(max = 255) String email,
            @Size(max = 40) String phone) {}

    public record PatientResponse(
            UUID id, String fullName, String email, String phone, Instant createdAt) {
        static PatientResponse from(Patient p) {
            return new PatientResponse(
                    p.getId(), p.getFullName(), p.getEmail(), p.getPhone(), p.getCreatedAt());
        }
    }
}
