# Security

## Principles

- **Never trust the frontend.** Every endpoint enforces authorization server-side via Spring Security method-level checks (`@PreAuthorize`), regardless of what the UI shows or hides.
- **Least privilege by default.** `SecurityConfig` denies any request that isn't explicitly permitted; new endpoints are secure by default, not by omission.
- **No secrets in git.** Real values live in `.env` (gitignored) or the deployment platform's secret store; `.env.example` documents the shape only, with obviously-fake defaults.
- **No leaking internals.** `GlobalExceptionHandler` converts every exception into the standard `{timestamp, status, code, message, errors}` shape; stack traces and raw exception messages never reach the client (`server.error.include-stacktrace=never`).

## Authentication (Phase 2)

- Password hashing: BCrypt, strength 12.
- Access token: short-lived JWT (default 15 min, configurable).
- Refresh token: longer-lived, rotated on every use, stored server-side (Redis) so it can be revoked; reusing a rotated-out refresh token invalidates the whole token family (replay detection).
- Sessions/devices are enumerable and individually revocable by the user.

## Authorization (RBAC)

Granular permissions (`users.view`, `inventory.create`, `finance.export`, ...) are grouped into roles (`SUPER_ADMIN`, `ADMIN`, `HR_MANAGER`, ...). A user's effective permission set is the union of their roles' permissions. Every controller method that touches business data is annotated with the exact permission it requires — there is no module with only a role-level check when a finer-grained permission applies.

## Auditing

Every state-changing action on a security- or compliance-relevant entity (user/role/permission changes, stock/order/invoice/payment mutations, login attempts, password changes) writes an `audit_logs` row: actor, action, entity, timestamp, result, metadata. This is real, queryable data from day one — audit logging is not something bolted on for show.

## Security events

Authentication-adjacent activity (failed logins, new-device logins, permission-denied hits, password resets) also writes to `security_events`, which powers the Security Center. Like the audit log, this is populated by real application code paths, never seeded with fake rows to make a dashboard look populated.

## OWASP-aligned controls

- Parameterized queries only (JPA/Hibernate) — no string-concatenated SQL.
- Bean Validation on every request DTO; DTOs are explicit allow-lists of fields (no `@Entity` bound directly to a request body), which also prevents mass-assignment.
- Rate limiting on authentication endpoints (login, refresh, password reset) backed by Redis.
- Strict CORS (`app.cors.allowed-origins`, configured per environment, not `*`).
- Security headers: `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, HSTS.
- CSRF protection is not needed for the stateless, bearer-token JSON API (no cookie-based session), but is revisited if any cookie-based flow is ever introduced.

## Security review (Phase 8)

A focused security review of everything built in Phases 4-6 (sales/purchases/invoicing, HR/finance/production/logistics, dashboard/notifications/search/themes) found no high- or medium-confidence vulnerabilities. Specifically verified: the new WebSocket/STOMP layer authenticates the CONNECT frame with the same `JwtService` REST uses and can't be used to subscribe to another user's private queue; global search gates every result category on the matching module's `.view` permission before querying it; every notification endpoint is scoped server-side to the caller's own `userId` (no IDOR on `markRead`); every new mutating endpoint carries a `@PreAuthorize` consistent with the existing `module.action` convention. One candidate (no maker/checker separation on expense approval - a `finance.create` holder can approve/pay their own submitted expense) was investigated and found to be a pre-existing characteristic of the module-level RBAC model itself (the same pattern already exists for purchase-order approval), not a defect introduced by this work - documented here rather than silently dropped, since a future phase may want a dedicated approval permission if that separation becomes a real requirement.

## AI assistant boundary

The AI assistant and any AI-driven insight only ever queries data through the same permission-checked service layer the REST API uses. It is never granted a raw database connection or an unfiltered query path, so it cannot show a user data their role wouldn't otherwise let them see.
