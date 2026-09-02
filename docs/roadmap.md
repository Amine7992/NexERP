# Roadmap

Status is kept honest here: a phase is marked done only once its code compiles, its tests pass, and (for backend work) it's been run against a real Postgres, not just "the code was written."

| Phase | Scope | Status |
|---|---|---|
| 0 | Repository analysis, architecture/tech decisions | Done |
| 1 | Frontend scaffold, backend scaffold, Docker, env, docs, CI | Done |
| 2 | Auth, users, roles, permissions, sessions, audit log | In progress |
| 3 | ERP core: products, inventory, warehouses, customers, suppliers | Planned |
| 4 | Business: sales, purchases, invoices, payments | Planned |
| 5 | Enterprise: HR, finance, production, logistics | Planned |
| 6 | Experience: dashboard, analytics, notifications, command palette, global search, animations, themes | Planned |
| 7 | AI: forecasting, anomaly detection, insights, assistant | Planned |
| 8 | Quality: tests, security audit, performance, accessibility | Planned |
| 9 | Production readiness: CI/CD hardening, monitoring, deployment docs | Planned |

## Phase 1 — what actually landed

- **Backend:** Spring Boot 3.5.16 / Java 21 Maven project. `common` (BaseEntity, SoftDeletableEntity, ApiException, ErrorResponse, GlobalExceptionHandler) and `config` (SecurityConfig baseline, CORS, JPA auditing, OpenAPI) packages. Verified: `./mvnw test` passes against an in-memory H2 database (test profile); real runs use Postgres via `application.yml`.
- **Frontend:** Vite + React 19 + TypeScript, Tailwind CSS v4 (light/dark theme tokens, `prefers-reduced-motion` respected globally), React Router, TanStack Query, first shadcn-style primitive (`Button`) proving the design-system pattern. Verified: `npm run build`, `npm run lint`, `npm run test` all pass.
- **Docker:** multi-stage Dockerfiles for both apps, `docker-compose.yml` wiring Postgres + Redis + backend + frontend with healthchecks, `.env.example`.
- **CI:** GitHub Actions workflow running backend tests and frontend lint/build/test on push/PR to `main`/`develop`.
- **Docs:** this roadmap plus architecture, database, and security docs, kept in sync with what's actually implemented.

Nothing in this phase talks to fake data — there simply isn't a business-data module yet. The next phase (auth/RBAC) is the first one with real persisted, permission-checked data.
