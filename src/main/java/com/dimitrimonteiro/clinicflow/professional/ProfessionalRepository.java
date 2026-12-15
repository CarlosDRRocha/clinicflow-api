package com.dimitrimonteiro.clinicflow.professional;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Every query is tenant-scoped. There is intentionally no plain findById usage in services: an id
 * from another clinic must behave as "not found".
 */
public interface ProfessionalRepository extends JpaRepository<Professional, UUID> {
    Optional<Professional> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<Professional> findByTenantId(UUID tenantId, Pageable pageable);
}
