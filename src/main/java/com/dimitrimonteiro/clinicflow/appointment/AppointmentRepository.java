package com.dimitrimonteiro.clinicflow.appointment;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    Optional<Appointment> findByIdAndTenantId(UUID id, UUID tenantId);

    /**
     * Overlap test for half-open ranges [startsAt, endsAt): an existing appointment conflicts iff
     * it starts before the new one ends AND ends after the new one starts. Back-to-back
     * appointments do not conflict. Only SCHEDULED appointments block a slot; cancelled ones free
     * it.
     */
    @Query(
            """
            SELECT COUNT(a) > 0 FROM Appointment a
            WHERE a.tenantId = :tenantId
              AND a.professionalId = :professionalId
              AND a.status = com.dimitrimonteiro.clinicflow.appointment.AppointmentStatus.SCHEDULED
              AND a.startsAt < :endsAt
              AND a.endsAt > :startsAt
            """)
    boolean existsOverlapping(
            @Param("tenantId") UUID tenantId,
            @Param("professionalId") UUID professionalId,
            @Param("startsAt") Instant startsAt,
            @Param("endsAt") Instant endsAt);

    @Query(
            """
            SELECT a FROM Appointment a
            WHERE a.tenantId = :tenantId
              AND (:professionalId IS NULL OR a.professionalId = :professionalId)
              AND (:status IS NULL OR a.status = :status)
              AND (:from IS NULL OR a.startsAt >= :from)
              AND (:to IS NULL OR a.startsAt < :to)
            ORDER BY a.startsAt ASC
            """)
    Page<Appointment> search(
            @Param("tenantId") UUID tenantId,
            @Param("professionalId") UUID professionalId,
            @Param("status") AppointmentStatus status,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);
}
