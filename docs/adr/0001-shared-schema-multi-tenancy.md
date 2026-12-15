# ADR-0001: Shared-schema multi-tenancy with `tenant_id`

## Status
Accepted

## Context
ClinicFlow serves many clinics (tenants) from one deployment. Options:
database-per-tenant, schema-per-tenant, or shared schema with a `tenant_id`
column on every tenant-scoped table.

## Decision
Shared database, shared schema, `tenant_id` on every tenant-scoped table,
with composite indexes starting at `tenant_id` (e.g.
`idx_appointments_tenant_starts (tenant_id, starts_at)`).

The tenant id is taken **only from the verified JWT** (see ADR-0002), never
from a request body, query parameter, or header. Every repository query for
tenant-scoped data includes the tenant id (`findByIdAndTenantId`,
`findByTenantId`, ...). There is deliberately no code path that loads a
patient/professional/appointment by id alone.

Cross-tenant access returns **404 Not Found**, not 403: the API does not
confirm that another clinic's record exists.

## Consequences
- Simplest operations story: one database, one migration set, easy
  cross-tenant reporting for the platform operator.
- Isolation is an application-level invariant, so it is enforced by
  convention + tests (`TenantIsolationIT`, API tests) rather than by the
  database. A missing `tenant_id` predicate is the main risk; the repository
  naming convention makes that visible in review.
- Noisy-neighbor and per-tenant backup/restore are harder than with
  database-per-tenant. Acceptable for the MVP; the `tenant_id` column keeps
  a future split by tenant possible.
- PostgreSQL Row-Level Security would be a strong second line of defense
  and is on the roadmap.
