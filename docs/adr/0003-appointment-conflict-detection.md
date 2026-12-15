# ADR-0003: Appointment conflict detection (service check + DB exclusion constraint)

## Status
Accepted

## Context
A professional must never have two overlapping scheduled appointments.
Checking only in application code has a race: two concurrent requests can
both pass the check and both insert.

## Decision
Defense in depth, two layers:

1. **Service layer** (`AppointmentService.book`): before inserting, query
   for an overlapping `SCHEDULED` appointment for the same professional in
   the caller's tenant. Overlap uses half-open ranges
   `[startsAt, endsAt)`: conflict iff `existing.startsAt < new.endsAt AND
   existing.endsAt > new.startsAt`. Back-to-back appointments are allowed,
   and cancelled appointments free their slot. A conflict returns
   **409 Conflict** as an RFC 7807 problem.
2. **Database layer** (Flyway `V1`): a PostgreSQL exclusion constraint
   makes double-booking impossible even under races or direct SQL:

   ```sql
   EXCLUDE USING gist (
       professional_id WITH =,
       tstzrange(starts_at, ends_at) WITH &&
   ) WHERE (status = 'SCHEDULED')
   ```

   The service flushes inside the transaction so a constraint violation
   surfaces as a 409, not a 500 after the response.

Mutable entities also carry a JPA `@Version` column (optimistic locking),
so concurrent updates fail loudly instead of silently overwriting.

## Consequences
- The invariant holds even if a future code path forgets the service check.
- Requires the `btree_gist` extension (created in the migration).
- The constraint is PostgreSQL-specific, which is fine: PostgreSQL is the
  production database. The H2 test profile relies on the service check;
  the Testcontainers IT verifies the constraint against real PostgreSQL.
