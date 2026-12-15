package com.dimitrimonteiro.clinicflow.patient;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Tenant-scoped queries only; see ProfessionalRepository for the rationale. */
public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Optional<Patient> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<Patient> findByTenantId(UUID tenantId, Pageable pageable);
}
