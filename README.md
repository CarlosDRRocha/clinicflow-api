# ClinicFlow API

[![CI](https://github.com/CarlosDRRocha/clinicflow-api/actions/workflows/ci.yml/badge.svg)](https://github.com/CarlosDRRocha/clinicflow-api/actions/workflows/ci.yml)

A multi-tenant appointment scheduling API for clinics, built with
**Java 21 + Spring Boot 3**. Each clinic (tenant) manages its own
professionals, patients, and appointments, with strict tenant isolation and
double-booking prevention enforced at both the service and database layers.

> Status: MVP / portfolio project. All seed data is synthetic — there is no
> real health data anywhere in this repository.

## Why this project

Small clinics often run scheduling on spreadsheets or single-clinic tools.
ClinicFlow is the backend for a SaaS product where many clinics share one
deployment safely: a receptionist from Clinic A must never see, book
against, or even confirm the existence of Clinic B's records, and a
professional must never be double-booked — even when two receptionists click
"book" at the same moment.

## Features

- **Multi-tenancy** — shared schema, `tenant_id` on every tenant-scoped
  table; the tenant is derived from the JWT, never from client input.
  Cross-tenant access returns `404` (existence is not leaked).
- **Authentication & authorization** — BCrypt passwords, short-lived JWTs
  (1 h), `ADMIN` / `RECEPTIONIST` roles enforced in the service layer.
- **Appointment booking with conflict detection** — service-layer overlap
  check plus a PostgreSQL `EXCLUDE` constraint as a race-proof backstop
  (see [ADR-0003](docs/adr/0003-appointment-conflict-detection.md)).
- **RFC 7807 errors** — every error is `application/problem+json`
  (`ProblemDetail`), including bean-validation failures with field errors.
- **OpenAPI / Swagger UI** — interactive docs at `/swagger-ui.html`.
- **Flyway migrations** — schema and (optional) synthetic demo seed are
  versioned SQL; Hibernate runs with `ddl-auto: validate`.
- **Tests** — unit tests for booking rules, MockMvc API tests (H2 profile,
  no Docker needed), and Testcontainers integration tests against real
  PostgreSQL (booking flow, tenant isolation, DB constraint).
- **Observability** — SLF4J logging with correlation id + tenant id in the
  MDC (`X-Correlation-Id` response header), Actuator health/info endpoints.
- **Code quality** — Spotless + google-java-format (AOSP style) checked in
  `mvn verify` and CI; `.editorconfig`; DTO records at the API boundary
  (JPA entities never leak); constructor injection; typed, validated
  configuration properties; secrets only via environment variables.

## Architecture

Feature-based packages with a clean layering inside each feature.
Dependencies point inward: controllers depend on services, services depend
on repositories and domain types, and nothing depends on controllers.

```
src/main/java/com/dimitrimonteiro/clinicflow/
├── ClinicFlowApplication.java
├── config/          Security, OpenAPI, typed JwtProperties, correlation-id filter
├── auth/            Login, JWT issuing/verification, AuthenticatedUser principal
├── tenant/          Tenant entity + repository
├── user/            AppUser, Role (ADMIN / RECEPTIONIST)
├── professional/    Controller → Service → Repository, DTO records
├── patient/         Controller → Service → Repository, DTO records
├── appointment/     Booking rules, overlap check, cancellation
└── common/          Domain exceptions, RFC 7807 handler, PageResponse
```

Design decisions are recorded as ADRs in [`docs/adr/`](docs/adr/):

1. [Shared-schema multi-tenancy with `tenant_id`](docs/adr/0001-shared-schema-multi-tenancy.md)
2. [Stateless JWT authentication](docs/adr/0002-stateless-jwt-authentication.md)
3. [Appointment conflict detection](docs/adr/0003-appointment-conflict-detection.md)

### Key trade-offs (honest list)

- **Shared schema** is operationally simple, but tenant isolation is an
  application-level invariant. It is protected by tenant-scoped repository
  methods (no bare `findById` on tenant data) and dedicated isolation
  tests. PostgreSQL Row-Level Security is a planned second line of defense.
- **Stateless JWTs** cannot be revoked before expiry; the 1-hour lifetime
  bounds the risk. Refresh tokens are future work.
- **Globally unique user emails** let login resolve the tenant from the
  email alone; the same person cannot yet belong to two clinics with one
  email.
- **404 instead of 403** for cross-tenant access avoids leaking record
  existence, at the cost of slightly harder debugging for legitimate users.

## Tech stack

| Area        | Choice                                            |
|-------------|---------------------------------------------------|
| Language    | Java 21                                           |
| Framework   | Spring Boot 3.4 (Web, Data JPA, Security, Validation, Actuator) |
| Database    | PostgreSQL 16, Flyway migrations                  |
| Auth        | JWT (jjwt), BCrypt                                |
| API docs    | springdoc-openapi (Swagger UI)                    |
| Tests       | JUnit 5, Mockito, MockMvc, Testcontainers, H2 (test-only profile) |
| Build / CI  | Maven wrapper, Spotless, GitHub Actions           |
| Runtime     | Docker Compose (app + PostgreSQL), multi-stage Dockerfile |

## Running locally

### Option A: Docker Compose (recommended)

```bash
cp .env.example .env   # optional; dev defaults work out of the box
docker compose up --build
```

The API starts on <http://localhost:8080> with the synthetic demo seed.
Swagger UI: <http://localhost:8080/swagger-ui.html>

### Option B: Maven + your own PostgreSQL

```bash
# PostgreSQL 16 running locally with database/user/password = clinicflow*
./mvnw spring-boot:run
```

Configuration is via environment variables (see `.env.example`):
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (≥ 32 chars),
`JWT_EXPIRATION`, `FLYWAY_LOCATIONS`. The defaults in `application.yml`
are **dev-only**; always override `DB_PASSWORD` and `JWT_SECRET` outside
local development. To run without the demo seed:
`FLYWAY_LOCATIONS=classpath:db/migration`.

## Demo credentials (synthetic seed only)

| Email                  | Password   | Role         | Tenant      |
|------------------------|------------|--------------|-------------|
| `admin@demo.clinic`    | `Demo123!` | ADMIN        | Demo Clinic |
| `reception@demo.clinic`| `Demo123!` | RECEPTIONIST | Demo Clinic |
| `admin@other.clinic`   | `Demo123!` | ADMIN        | Other Clinic |

## API examples

```bash
# 1. Log in
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@demo.clinic","password":"Demo123!"}' | jq -r .accessToken)

# 2. List professionals in your clinic
curl -s http://localhost:8080/api/v1/professionals \
  -H "Authorization: Bearer $TOKEN" | jq

# 3. Register a patient
curl -s -X POST http://localhost:8080/api/v1/patients \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"fullName":"Demo Patient Two","email":"two@example.com"}' | jq

# 4. Book an appointment (use ids from steps 2–3; seeded ids also work)
curl -s -X POST http://localhost:8080/api/v1/appointments \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{
        "professionalId":"dddddddd-dddd-dddd-dddd-dddddddddddd",
        "patientId":"ffffffff-ffff-ffff-ffff-ffffffffffff",
        "startsAt":"2027-01-10T14:00:00Z",
        "endsAt":"2027-01-10T15:00:00Z"
      }' | jq

# Booking an overlapping slot for the same professional returns 409:
# {"type":"https://clinicflow.example/problems/conflict","title":"Conflict",
#  "status":409,"detail":"Professional already has a scheduled appointment..."}

# 5. Cancel an appointment (frees the slot)
curl -s -X PATCH http://localhost:8080/api/v1/appointments/<id>/cancel \
  -H "Authorization: Bearer $TOKEN" | jq
```

Main endpoints:

| Method | Path                              | Who           | Description                    |
|--------|-----------------------------------|---------------|--------------------------------|
| POST   | `/api/v1/auth/login`              | public        | Log in, receive JWT            |
| GET    | `/api/v1/auth/me`                 | authenticated | Identity from the JWT          |
| POST   | `/api/v1/professionals`           | ADMIN         | Create professional            |
| GET    | `/api/v1/professionals[/{id}]`    | authenticated | List / get professionals       |
| PUT    | `/api/v1/professionals/{id}`      | ADMIN         | Update professional            |
| POST   | `/api/v1/patients`                | authenticated | Register patient               |
| GET    | `/api/v1/patients[/{id}]`         | authenticated | List / get patients            |
| PUT    | `/api/v1/patients/{id}`           | authenticated | Update patient                 |
| POST   | `/api/v1/appointments`            | authenticated | Book (409 on overlap)          |
| GET    | `/api/v1/appointments[/{id}]`     | authenticated | List (filters: `professionalId`, `status`, `from`, `to`) / get |
| PATCH  | `/api/v1/appointments/{id}/cancel`| authenticated | Cancel, freeing the slot       |

All list endpoints are paginated (`page`, `size`, `sort`) and return
`{content, page, size, totalElements, totalPages}`. All timestamps are
UTC ISO-8601 instants; clients convert to the clinic's timezone for display.

## Tests

```bash
./mvnw verify
```

- **Unit tests** (`AppointmentServiceTest`) — overlap, cross-tenant
  references, invalid ranges.
- **API tests** (`ClinicFlowApiTest`, H2 PostgreSQL-compat profile) —
  login, booking flow incl. back-to-back and cancel-frees-slot, tenant
  isolation, role enforcement, validation problem responses. These run
  anywhere, no Docker required.
- **Integration tests** (`*IT`, Testcontainers + real PostgreSQL + Flyway)
  — booking flow including the DB exclusion constraint, and tenant
  isolation against the seeded data. They run in CI (GitHub Actions has
  Docker) and are skipped automatically on machines without Docker
  (`disabledWithoutDocker`).

## Roadmap

- Angular/React frontend (calendar view, booking flow)
- Refresh tokens + logout/revocation; per-tenant user invites
- PostgreSQL Row-Level Security as a second isolation layer
- Professional availability/working hours, rescheduling, reminders
- Audit log, metrics (Micrometer/Prometheus), structured JSON logs
- Tenant onboarding (self-service clinic signup)

## License

MIT — see [LICENSE](LICENSE).
