-- ClinicFlow schema: shared database, shared schema, tenant_id on every
-- tenant-scoped table (see docs/adr/0001-shared-schema-multi-tenancy.md).

CREATE EXTENSION IF NOT EXISTS pgcrypto;   -- gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS btree_gist; -- exclusion constraint below

CREATE TABLE tenants (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(160) NOT NULL,
    slug       VARCHAR(80)  NOT NULL UNIQUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE app_users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id     UUID NOT NULL REFERENCES tenants (id),
    -- Email is globally unique in the MVP so login can resolve the tenant
    -- from the email alone (trade-off documented in ADR-0002).
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(160) NOT NULL,
    role          VARCHAR(32)  NOT NULL CHECK (role IN ('ADMIN', 'RECEPTIONIST')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_app_users_tenant ON app_users (tenant_id);

CREATE TABLE professionals (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID NOT NULL REFERENCES tenants (id),
    full_name   VARCHAR(160) NOT NULL,
    specialty   VARCHAR(120) NOT NULL,
    email       VARCHAR(255),
    version     BIGINT NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_professionals_tenant ON professionals (tenant_id);

CREATE TABLE patients (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id   UUID NOT NULL REFERENCES tenants (id),
    full_name   VARCHAR(160) NOT NULL,
    email       VARCHAR(255),
    phone       VARCHAR(40),
    version     BIGINT NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_patients_tenant ON patients (tenant_id);

CREATE TABLE appointments (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       UUID NOT NULL REFERENCES tenants (id),
    professional_id UUID NOT NULL REFERENCES professionals (id),
    patient_id      UUID NOT NULL REFERENCES patients (id),
    starts_at       TIMESTAMPTZ NOT NULL,
    ends_at         TIMESTAMPTZ NOT NULL,
    status          VARCHAR(32) NOT NULL DEFAULT 'SCHEDULED'
                    CHECK (status IN ('SCHEDULED', 'CANCELLED', 'COMPLETED')),
    notes           VARCHAR(500),
    version         BIGINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_appointment_range CHECK (ends_at > starts_at),
    -- Database-level backstop against double-booking: two SCHEDULED
    -- appointments for the same professional cannot overlap in time,
    -- even if two requests race past the service-layer check.
    -- Ranges are [starts_at, ends_at), so back-to-back appointments are OK.
    CONSTRAINT excl_appointment_no_overlap
        EXCLUDE USING gist (
            professional_id WITH =,
            tstzrange(starts_at, ends_at) WITH &&
        ) WHERE (status = 'SCHEDULED')
);
CREATE INDEX idx_appointments_tenant_starts ON appointments (tenant_id, starts_at);
CREATE INDEX idx_appointments_professional ON appointments (professional_id, starts_at);
