# Architecture

## Style: modular monolith

NexERP is one deployable Spring Boot application, not a microservices system. Each business domain (auth, users, inventory, sales, ...) lives in its own top-level package under `backend/src/main/java/com/nexerp/` with its own controller/service/repository/DTO layers and does not reach into another domain's internals directly — cross-domain calls go through a domain's public service interface. This keeps the system simple to run, test, and reason about while leaving a clean seam to extract a domain into its own service later, if the business ever needs that. Kafka, Kubernetes, and a distributed architecture are deliberately out of scope until there's a concrete reason for them.

```text
                    CLIENT (browser)
                         │
                         ▼
                  React SPA (Vite)
                         │
                   HTTPS / REST
                   WebSocket (STOMP)
                         │
                         ▼
                Spring Boot API (single deployable)
        ┌───────────────┼────────────────┐
        │                │                │
      auth/rbac       domain modules     ai/*
   (users, roles,    (inventory, sales,  (forecasting,
   permissions,       purchases, hr,     anomaly detection,
   sessions)          finance, ...)      insights, assistant)
        │                │                │
        └────────────────┼────────────────┘
                         │
                    PostgreSQL
                         │
                       Redis
       (sessions/refresh tokens, cache, rate limiting)
```

## Backend package layout

```text
backend/src/main/java/com/nexerp/
  common/       shared building blocks: BaseEntity, ApiException, GlobalExceptionHandler, pagination helpers
  config/       Spring configuration: security, CORS, OpenAPI, JPA auditing, WebSocket
  auth/         authentication: login, refresh tokens, password reset  (Phase 2)
  users/        user accounts and profiles                            (Phase 2)
  rbac/         roles, permissions, role-permission and user-role mapping (Phase 2)
  audit/        audit log + security event persistence and querying    (Phase 2)
  ... one package per business module, added as each phase is built
```

Each domain package follows the same internal shape: `web/` (REST controllers + DTOs), `domain/` (JPA entities), `repository/`, `service/`. Business logic lives in services, never in controllers or React components (rule enforced across the codebase — see `docs/backend.md` / `docs/frontend.md`).

## Frontend layout

```text
frontend/src/
  app/            routing, providers (query client, router)
  components/ui/  reusable design-system primitives (Button, Card, ...), grown incrementally per module need
  features/       one folder per business module's screens/hooks, added as each module ships
  lib/            api client, utils (cn, formatting), shared hooks
```

## Why these version choices

- **Spring Boot 3.5 / Java 21**, not the newer Spring Boot 4 line: Boot 4 shipped after this project's knowledge base was formed, so pinning to the well-understood 3.5 LTS-track release avoids shipping code built on guessed API behavior.
- **PostgreSQL** for the system of record, **Redis** for refresh-token/session storage, caching, and rate-limit counters — not a second database, just a different access pattern for ephemeral/fast-moving data.
- **React + Vite + TanStack Query**: server state (API data) is owned by React Query; local/UI state uses component state or Zustand where it needs to cross component boundaries — no separate global store duplicating server data.

## Real-time

WebSocket (STOMP over SockJS-compatible endpoint) is used for notifications, stock updates, and dashboard pushes once those modules exist. It is not used to replace the REST API for standard CRUD.
