# ADR-0002: Stateless JWT authentication

## Status
Accepted

## Context
The API will be consumed by a web frontend (Angular/React) and possibly
mobile clients. We need authentication that carries the caller's tenant and
role, works across horizontally scaled instances, and does not require
server-side session storage for the MVP.

## Decision
- `POST /api/v1/auth/login` verifies email + BCrypt-hashed password and
  issues a short-lived (1 hour) HS256 JWT containing `sub` (email), `uid`,
  `tenantId`, and `role` claims.
- A servlet filter verifies the signature on every request and builds the
  `AuthenticatedUser` principal from the claims. Sessions are stateless
  (`SessionCreationPolicy.STATELESS`), CSRF is disabled because no cookies
  are used, and authorization is checked in the service layer as well as
  with `@PreAuthorize` on controllers.
- The signing secret comes from the `JWT_SECRET` environment variable,
  bound through typed, validated `@ConfigurationProperties`
  (`JwtProperties`); the application refuses to start with a secret shorter
  than 32 characters.
- User emails are globally unique in the MVP, so login can resolve the
  tenant from the email alone. Trade-off: the same person cannot have
  accounts in two clinics with the same email yet.

## Consequences
- No session store to operate; any instance can verify any token.
- Tokens cannot be revoked before expiry. With a 1-hour lifetime this is
  acceptable for the MVP; refresh tokens / a denylist are future work.
- Tenant and role changes take effect on next login, not immediately.
