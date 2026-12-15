package com.dimitrimonteiro.clinicflow.professional;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class ProfessionalDtos {

    private ProfessionalDtos() {}

    public record ProfessionalRequest(
            @NotBlank @Size(max = 160) String fullName,
            @NotBlank @Size(max = 120) String specialty,
            @Email @Size(max = 255) String email) {}

    public record ProfessionalResponse(
            UUID id, String fullName, String specialty, String email, Instant createdAt) {
        static ProfessionalResponse from(Professional p) {
            return new ProfessionalResponse(
                    p.getId(), p.getFullName(), p.getSpecialty(), p.getEmail(), p.getCreatedAt());
        }
    }
}
